package com.portocarrero.alfredo.deduplicationpaymentengine.model;

import java.math.BigDecimal;

public record MetricsResponse(
      long activeRecords,
      long recentAttempts,
      long allowed,
      long blockedDuplicates,
      long allowedRetries,
      BigDecimal estimatedAmountProtected
) {
}
