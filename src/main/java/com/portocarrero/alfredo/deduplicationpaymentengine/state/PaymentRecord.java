package com.portocarrero.alfredo.deduplicationpaymentengine.state;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentFingerprint;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;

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
