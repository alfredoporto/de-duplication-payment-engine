package com.portocarrero.alfredo.deduplicationpaymentengine.infrastructure.cleanup;

import com.portocarrero.alfredo.deduplicationpaymentengine.core.port.PaymentStateStore;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
public class ExpiredPaymentCleanupJob {
   private final PaymentStateStore stateStore;
   private final Clock clock;

   public ExpiredPaymentCleanupJob(PaymentStateStore stateStore, Clock clock) {
      this.stateStore = stateStore;
      this.clock = clock;
   }

   @Scheduled(fixedDelayString = "${deduplication.payment.cleanup-interval:1m}")
   public void cleanupExpiredRecords() {
      stateStore.cleanupExpired(clock.instant());
   }
}
