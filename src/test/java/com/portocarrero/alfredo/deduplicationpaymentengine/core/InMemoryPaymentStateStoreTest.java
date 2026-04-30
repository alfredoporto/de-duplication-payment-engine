package com.portocarrero.alfredo.deduplicationpaymentengine.core;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.config.PaymentDeduplicationProperties;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DeduplicationDecision;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DuplicateReason;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentMethod;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;
import com.portocarrero.alfredo.deduplicationpaymentengine.infrastructure.memory.InMemoryPaymentStateStore;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

class InMemoryPaymentStateStoreTest {
   private static final Instant BASE_TIME = Instant.parse("2026-04-30T10:00:00Z");

   private final InMemoryPaymentStateStore stateStore = new InMemoryPaymentStateStore(properties());

   @Test
   void allowsOriginalAndBlocksDuplicateWithinWindow() {
      var original = request("req-1", "order-1", PaymentStatus.SUCCEEDED);
      var duplicate = request("req-2", "order-1", PaymentStatus.SUCCEEDED);

      var first = stateStore.evaluate(original, original.processorStatus(), BASE_TIME);
      var second = stateStore.evaluate(duplicate, duplicate.processorStatus(), BASE_TIME.plusSeconds(2));

      assertThat(first.decision()).isEqualTo(DeduplicationDecision.ALLOWED);
      assertThat(second.decision()).isEqualTo(DeduplicationDecision.BLOCKED_DUPLICATE);
      assertThat(second.originalRequestId()).isEqualTo("req-1");
      assertThat(second.status()).isEqualTo(PaymentStatus.SUCCEEDED);
   }

   @Test
   void allowsNewOriginalAfterDuplicateWindow() {
      var first = stateStore.evaluate(request("req-1", "order-1", PaymentStatus.SUCCEEDED), PaymentStatus.SUCCEEDED, BASE_TIME);
      var second = stateStore.evaluate(
            request("req-2", "order-1", PaymentStatus.SUCCEEDED),
            PaymentStatus.SUCCEEDED,
            BASE_TIME.plus(Duration.ofMinutes(6)));

      assertThat(first.decision()).isEqualTo(DeduplicationDecision.ALLOWED);
      assertThat(second.decision()).isEqualTo(DeduplicationDecision.ALLOWED);
      assertThat(second.originalRequestId()).isEqualTo("req-2");
   }

   @Test
   void failedOriginalAllowsRetry() {
      stateStore.evaluate(request("req-1", "order-1", PaymentStatus.FAILED), PaymentStatus.FAILED, BASE_TIME);

      var retry = stateStore.evaluate(
            request("req-2", "order-1", PaymentStatus.SUCCEEDED),
            PaymentStatus.SUCCEEDED,
            BASE_TIME.plusSeconds(30));

      assertThat(retry.decision()).isEqualTo(DeduplicationDecision.ALLOWED_RETRY);
      assertThat(retry.status()).isEqualTo(PaymentStatus.SUCCEEDED);
      assertThat(retry.originalRequestId()).isEqualTo("req-2");
   }

   @Test
   void timedOutOriginalBlocksDuplicateBecauseProcessorOutcomeIsUnknown() {
      stateStore.evaluate(request("req-1", "order-1", PaymentStatus.TIMED_OUT), PaymentStatus.TIMED_OUT, BASE_TIME);

      var retry = stateStore.evaluate(
            request("req-2", "order-1", PaymentStatus.SUCCEEDED),
            PaymentStatus.SUCCEEDED,
            BASE_TIME.plusSeconds(30));

      assertThat(retry.decision()).isEqualTo(DeduplicationDecision.BLOCKED_DUPLICATE);
      assertThat(retry.status()).isEqualTo(PaymentStatus.TIMED_OUT);
      assertThat(retry.originalRequestId()).isEqualTo("req-1");
   }

   @Test
   void duplicateIsBlockedWhileOriginalReservationIsPending() {
      var original = stateStore.reserve(request("req-1", "order-1", PaymentStatus.SUCCEEDED), BASE_TIME);
      var duplicate = stateStore.reserve(request("req-2", "order-1", PaymentStatus.SUCCEEDED), BASE_TIME.plusSeconds(1));

      assertThat(original.shouldProcess()).isTrue();
      assertThat(original.response().status()).isEqualTo(PaymentStatus.PENDING);
      assertThat(duplicate.shouldProcess()).isFalse();
      assertThat(duplicate.response().decision()).isEqualTo(DeduplicationDecision.BLOCKED_DUPLICATE);
      assertThat(duplicate.response().reason()).isEqualTo(DuplicateReason.PAYMENT_IN_PROGRESS);
      assertThat(duplicate.response().originalRequestId()).isEqualTo("req-1");
   }

   @Test
   void concurrentDuplicatesProduceOneAllowedOriginal() throws InterruptedException {
      var workers = 32;
      var ready = new CountDownLatch(workers);
      var start = new CountDownLatch(1);
      var done = new CountDownLatch(workers);
      var responses = new ArrayList<DeduplicationDecision>();

      try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
         for (var index = 0; index < workers; index++) {
            var requestId = "req-" + index;
            executor.submit(() -> {
               ready.countDown();
               try {
                  start.await();
                  var response = stateStore.evaluate(
                        request(requestId, "order-hot", PaymentStatus.SUCCEEDED),
                        PaymentStatus.SUCCEEDED,
                        BASE_TIME);
                  synchronized (responses) {
                     responses.add(response.decision());
                  }
               }
               catch (InterruptedException ex) {
                  Thread.currentThread().interrupt();
               }
               finally {
                  done.countDown();
               }
            });
         }

         ready.await();
         start.countDown();
         done.await();
      }

      assertThat(responses).hasSize(workers);
      assertThat(responses).filteredOn(DeduplicationDecision.ALLOWED::equals).hasSize(1);
      assertThat(responses).filteredOn(DeduplicationDecision.BLOCKED_DUPLICATE::equals).hasSize(workers - 1);
   }

   @Test
   void recentAttemptsAreReturnedNewestFirstWithoutSorting() {
      stateStore.evaluate(request("req-1", "order-1", PaymentStatus.SUCCEEDED), PaymentStatus.SUCCEEDED, BASE_TIME);
      stateStore.evaluate(
            request("req-2", "order-2", PaymentStatus.SUCCEEDED),
            PaymentStatus.SUCCEEDED,
            BASE_TIME.plusSeconds(1));

      assertThat(stateStore.recentAttempts())
            .extracting("requestId")
            .containsExactly("req-2", "req-1");
   }

   private PaymentRequest request(String requestId, String orderId, PaymentStatus status) {
      return new PaymentRequest(
            requestId,
            "customer-1",
            orderId,
            new BigDecimal("250.00"),
            "THB",
            "merchant-1",
            PaymentMethod.CREDIT_CARD,
            BASE_TIME,
            status);
   }

   private PaymentDeduplicationProperties properties() {
      return new PaymentDeduplicationProperties(
            Duration.ofMinutes(5),
            Duration.ofMinutes(10),
            Duration.ofSeconds(30),
            1_000,
            null,
            null);
   }
}
