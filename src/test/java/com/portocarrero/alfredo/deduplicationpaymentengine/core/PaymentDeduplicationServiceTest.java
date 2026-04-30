package com.portocarrero.alfredo.deduplicationpaymentengine.core;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.config.PaymentDeduplicationProperties;
import com.portocarrero.alfredo.deduplicationpaymentengine.core.port.PaymentProcessorClient;
import com.portocarrero.alfredo.deduplicationpaymentengine.core.service.PaymentDeduplicationService;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DeduplicationDecision;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentMethod;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;
import com.portocarrero.alfredo.deduplicationpaymentengine.infrastructure.memory.InMemoryPaymentStateStore;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentDeduplicationServiceTest {
   private static final Instant BASE_TIME = Instant.parse("2026-04-30T10:00:00Z");

   @Test
   void duplicateRequestsDoNotReachProcessor() {
      var processor = new CountingProcessor();
      var service = new PaymentDeduplicationService(
            processor,
            new InMemoryPaymentStateStore(properties()),
            Clock.fixed(BASE_TIME, ZoneOffset.UTC));

      var original = service.evaluate(request("req-1", "order-1", PaymentStatus.SUCCEEDED));
      var duplicate = service.evaluate(request("req-2", "order-1", PaymentStatus.SUCCEEDED));

      assertThat(original.decision()).isEqualTo(DeduplicationDecision.ALLOWED);
      assertThat(original.status()).isEqualTo(PaymentStatus.SUCCEEDED);
      assertThat(duplicate.decision()).isEqualTo(DeduplicationDecision.BLOCKED_DUPLICATE);
      assertThat(duplicate.originalRequestId()).isEqualTo("req-1");
      assertThat(processor.calls()).isEqualTo(1);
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

   private static final class CountingProcessor implements PaymentProcessorClient {
      private final AtomicInteger calls = new AtomicInteger();

      @Override
      public PaymentStatus process(PaymentRequest request) {
         calls.incrementAndGet();
         return request.processorStatus();
      }

      int calls() {
         return calls.get();
      }
   }
}
