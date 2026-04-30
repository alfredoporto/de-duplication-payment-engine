package com.portocarrero.alfredo.deduplicationpaymentengine.model;

public enum DeduplicationDecision {
   ALLOWED,
   BLOCKED_DUPLICATE,
   ALLOWED_RETRY
}
