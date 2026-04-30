package com.portocarrero.alfredo.deduplicationpaymentengine.model;

import java.time.Instant;

public record PaymentRecord(
      PaymentFingerprint fingerprint,
      PaymentRequest originalRequest,
      PaymentStatus status,
      Instant firstSeenAt,
      Instant expiresAt
) {
   public boolean isExpired(Instant now) {
      return !expiresAt.isAfter(now);
   }
}
