package com.portocarrero.alfredo.deduplicationpaymentengine.config;

import com.portocarrero.alfredo.deduplicationpaymentengine.infrastructure.cleanup.ExpiredPaymentCleanupJob;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.SchedulingConfigurer;
import org.springframework.scheduling.config.ScheduledTaskRegistrar;

@Configuration
public class CleanupSchedulingConfiguration implements SchedulingConfigurer {
   private final ExpiredPaymentCleanupJob cleanupJob;
   private final PaymentDeduplicationProperties properties;

   public CleanupSchedulingConfiguration(
         ExpiredPaymentCleanupJob cleanupJob,
         PaymentDeduplicationProperties properties
   ) {
      this.cleanupJob = cleanupJob;
      this.properties = properties;
   }

   @Override
   public void configureTasks(ScheduledTaskRegistrar taskRegistrar) {
      taskRegistrar.addFixedDelayTask(cleanupJob::cleanupExpiredRecords, properties.cleanupInterval());
   }
}
