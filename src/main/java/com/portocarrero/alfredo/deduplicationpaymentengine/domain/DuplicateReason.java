package com.portocarrero.alfredo.deduplicationpaymentengine.domain;

public enum DuplicateReason {
   ORIGINAL_PAYMENT,
   PAYMENT_IN_PROGRESS,
   ORIGINAL_SUCCEEDED,
   ORIGINAL_TIMED_OUT_UNCERTAIN,
   ORIGINAL_FAILED_RETRY_ALLOWED,
   EXPIRED_OR_NEW
}
