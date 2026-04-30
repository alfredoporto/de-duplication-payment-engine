package com.portocarrero.alfredo.deduplicationpaymentengine.state;

import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DeduplicationDecision;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DuplicateReason;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentFingerprint;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;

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
