package com.portocarrero.alfredo.deduplicationpaymentengine.model;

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
}
