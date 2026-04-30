package com.portocarrero.alfredo.deduplicationpaymentengine.api.dto;

import java.util.List;

public record BatchPaymentResponse(
      int total,
      long allowed,
      long blocked,
      long retries,
      List<PaymentDecisionResponse> results,
      List<RowError> errors
) {
}
