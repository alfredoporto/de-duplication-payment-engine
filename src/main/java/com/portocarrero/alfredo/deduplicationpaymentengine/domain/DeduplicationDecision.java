package com.portocarrero.alfredo.deduplicationpaymentengine.domain;

public enum DeduplicationDecision {
   ALLOWED,
   BLOCKED_DUPLICATE,
   ALLOWED_RETRY
}
