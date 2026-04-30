package com.portocarrero.alfredo.deduplicationpaymentengine.model;

import java.time.Instant;

public record PaymentAttempt(
      String requestId,
      String originalRequestId,
      PaymentFingerprint fingerprint,
      DeduplicationDecision decision,
      DuplicateReason reason,
      PaymentStatus returnedStatus,
      Instant attemptedAt,
      Instant originalSeenAt
) {
}
