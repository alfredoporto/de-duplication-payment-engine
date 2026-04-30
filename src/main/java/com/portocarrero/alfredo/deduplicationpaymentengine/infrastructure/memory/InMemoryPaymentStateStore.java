package com.portocarrero.alfredo.deduplicationpaymentengine.infrastructure.memory;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.MetricsResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentDecisionResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.config.PaymentDeduplicationProperties;
import com.portocarrero.alfredo.deduplicationpaymentengine.core.port.PaymentStateStore;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DeduplicationDecision;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DuplicateReason;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentFingerprint;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentAttempt;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentRecord;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentReservation;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class InMemoryPaymentStateStore implements PaymentStateStore {
   private final ConcurrentHashMap<PaymentFingerprint, PaymentRecord> records = new ConcurrentHashMap<>();
   private final ConcurrentLinkedDeque<PaymentAttempt> attempts = new ConcurrentLinkedDeque<>();
   private final AtomicLong allowed = new AtomicLong();
   private final AtomicLong blocked = new AtomicLong();
   private final AtomicLong retries = new AtomicLong();
   private final AtomicReference<BigDecimal> estimatedAmountProtected = new AtomicReference<>(BigDecimal.ZERO);
   private final PaymentDeduplicationProperties properties;

   public InMemoryPaymentStateStore(PaymentDeduplicationProperties properties) {
      this.properties = properties;
   }

   /**
    * Performs a per-fingerprint optimistic CAS transition using ConcurrentHashMap conditional
    * operations. Contention retries only for the same fingerprint; unrelated payments proceed
    * independently. Failed originals are safely retryable; timed-out originals are blocked because
    * the processor outcome is unknown.
    */
   @Override
   public PaymentReservation reserve(PaymentRequest request, Instant now) {
      var fingerprint = PaymentFingerprint.from(request);

      while (true) {
         var existing = records.get(fingerprint);
         if (existing == null) {
            var record = newRecord(fingerprint, request, PaymentStatus.PENDING, now);
            if (records.putIfAbsent(fingerprint, record) == null) {
               return reservation(request, record, DeduplicationDecision.ALLOWED, DuplicateReason.ORIGINAL_PAYMENT, now, true);
            }
            continue;
         }

         if (existing.isExpired(now) || isOutsideDuplicateWindow(existing, now)) {
            var record = newRecord(fingerprint, request, PaymentStatus.PENDING, now);
            if (records.replace(fingerprint, existing, record)) {
               return reservation(request, record, DeduplicationDecision.ALLOWED, DuplicateReason.EXPIRED_OR_NEW, now, true);
            }
            continue;
         }

         if (existing.status() == PaymentStatus.FAILED) {
            var record = newRecord(fingerprint, request, PaymentStatus.PENDING, now);
            if (records.replace(fingerprint, existing, record)) {
               return reservation(
                  request,
                  record,
                  DeduplicationDecision.ALLOWED_RETRY,
                  DuplicateReason.ORIGINAL_FAILED_RETRY_ALLOWED,
                  now,
                  true);
            }
            continue;
         }

         var reason = switch (existing.status()) {
            case PENDING -> DuplicateReason.PAYMENT_IN_PROGRESS;
            case SUCCEEDED -> DuplicateReason.ORIGINAL_SUCCEEDED;
            case TIMED_OUT -> DuplicateReason.ORIGINAL_TIMED_OUT_UNCERTAIN;
            case FAILED -> DuplicateReason.ORIGINAL_FAILED_RETRY_ALLOWED;
         };
         return reservation(request, existing, DeduplicationDecision.BLOCKED_DUPLICATE, reason, now, false);
      }
   }

   @Override
   public PaymentDecisionResponse complete(PaymentReservation reservation, PaymentStatus processedStatus, Instant now) {
      if (!reservation.shouldProcess()) {
         return reservation.response();
      }
      var reserved = reservation.record();
      var completed = new PaymentRecord(
            reserved.fingerprint(),
            reserved.originalRequest(),
            processedStatus,
            reserved.firstSeenAt(),
            reserved.expiresAt());
      records.replace(reserved.fingerprint(), reserved, completed);
      return reservation.response().withStatus(processedStatus);
   }

   @Override
   public List<PaymentAttempt> recentAttempts() {
      return attempts.stream().toList();
   }

   @Override
   public MetricsResponse metrics() {
      return new MetricsResponse(
            records.mappingCount(),
            attempts.size(),
            allowed.get(),
            blocked.get(),
            retries.get(),
            estimatedAmountProtected.get());
   }

   @Override
   public int cleanupExpired(Instant now) {
      var expired = new ArrayList<PaymentFingerprint>();
      records.forEach((fingerprint, record) -> {
         if (record.isExpired(now)) {
            expired.add(fingerprint);
         }
      });
      expired.forEach(fingerprint -> {
         var record = records.get(fingerprint);
         if (record != null && record.isExpired(now)) {
            records.remove(fingerprint, record);
         }
      });
      return expired.size();
   }

   private PaymentReservation reservation(
         PaymentRequest request,
         PaymentRecord record,
         DeduplicationDecision decision,
         DuplicateReason reason,
         Instant now,
         boolean shouldProcess
   ) {
      var attempt = newAttempt(request, record, decision, reason, now);
      appendAttempt(attempt);
      updateMetrics(request, attempt);
      return new PaymentReservation(PaymentDecisionResponse.from(attempt, record), record, shouldProcess);
   }

   private boolean isOutsideDuplicateWindow(PaymentRecord record, Instant now) {
      return record.firstSeenAt().plus(properties.duplicateWindow()).isBefore(now);
   }

   private PaymentRecord newRecord(
         PaymentFingerprint fingerprint,
         PaymentRequest request,
         PaymentStatus status,
         Instant now
   ) {
      return new PaymentRecord(fingerprint, request, status, now, now.plus(properties.recordTtl()));
   }

   private PaymentAttempt newAttempt(
         PaymentRequest request,
         PaymentRecord record,
         DeduplicationDecision decision,
         DuplicateReason reason,
         Instant now
   ) {
      return new PaymentAttempt(
            request.requestId(),
            record.originalRequest().requestId(),
            record.fingerprint(),
            decision,
            reason,
            record.status(),
            now,
            record.firstSeenAt());
   }

   private void appendAttempt(PaymentAttempt attempt) {
      attempts.addFirst(attempt);
      while (attempts.size() > properties.maxAttemptHistory()) {
         attempts.pollLast();
      }
   }

   private void updateMetrics(PaymentRequest request, PaymentAttempt attempt) {
      switch (attempt.decision()) {
         case ALLOWED -> allowed.incrementAndGet();
         case ALLOWED_RETRY -> retries.incrementAndGet();
         case BLOCKED_DUPLICATE -> {
            blocked.incrementAndGet();
            estimatedAmountProtected.updateAndGet(current -> current.add(request.amount()));
         }
      }
   }
}
