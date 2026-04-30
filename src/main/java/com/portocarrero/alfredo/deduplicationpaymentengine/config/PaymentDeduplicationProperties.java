package com.portocarrero.alfredo.deduplicationpaymentengine.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "deduplication.payment")
public record PaymentDeduplicationProperties(
      Duration duplicateWindow,
      Duration recordTtl,
      Duration cleanupInterval,
      int maxAttemptHistory,
      CsvImport csvImport,
      Processor processor
) {
   public PaymentDeduplicationProperties {
      if (duplicateWindow == null) {
         duplicateWindow = Duration.ofMinutes(5);
      }
      if (recordTtl == null) {
         recordTtl = Duration.ofMinutes(10);
      }
      if (cleanupInterval == null) {
         cleanupInterval = Duration.ofMinutes(1);
      }
      if (maxAttemptHistory <= 0) {
         maxAttemptHistory = 10_000;
      }
      if (csvImport == null) {
         csvImport = new CsvImport(1_000, 16, 2_048);
      }
      if (processor == null) {
         processor = new Processor(Duration.ofSeconds(2), 20, Duration.ofSeconds(30));
      }
   }

   public record CsvImport(int maxRows, int maxColumns, int maxLineLength) {
      public CsvImport {
         if (maxRows <= 0) {
            maxRows = 1_000;
         }
         if (maxColumns <= 0) {
            maxColumns = 16;
         }
         if (maxLineLength <= 0) {
            maxLineLength = 2_048;
         }
      }
   }

   public record Processor(Duration timeout, int circuitBreakerFailureThreshold, Duration circuitBreakerOpenInterval) {
      public Processor {
         if (timeout == null) {
            timeout = Duration.ofSeconds(2);
         }
         if (circuitBreakerFailureThreshold <= 0) {
            circuitBreakerFailureThreshold = 20;
         }
         if (circuitBreakerOpenInterval == null) {
            circuitBreakerOpenInterval = Duration.ofSeconds(30);
         }
      }
   }
}
