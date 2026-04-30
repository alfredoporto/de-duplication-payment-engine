package com.portocarrero.alfredo.deduplicationpaymentengine.api.dto;

import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DeduplicationDecision;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DuplicateReason;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentAttempt;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentRecord;

import java.time.Instant;

public record PaymentDecisionResponse(
      String requestId,
      String originalRequestId,
      String fingerprint,
      DeduplicationDecision decision,
      DuplicateReason reason,
      PaymentStatus status,
      Instant attemptedAt,
      Instant originalSeenAt,
      Instant expiresAt
) {
   public static PaymentDecisionResponse from(PaymentAttempt attempt, PaymentRecord record) {
      return new PaymentDecisionResponse(
            attempt.requestId(),
            attempt.originalRequestId(),
            attempt.fingerprint().value(),
            attempt.decision(),
            attempt.reason(),
            attempt.returnedStatus(),
            attempt.attemptedAt(),
            attempt.originalSeenAt(),
            record.expiresAt());
   }

   public PaymentDecisionResponse withStatus(PaymentStatus newStatus) {
      return new PaymentDecisionResponse(
            requestId,
            originalRequestId,
            fingerprint,
            decision,
            reason,
            newStatus,
            attemptedAt,
            originalSeenAt,
            expiresAt);
   }
}
