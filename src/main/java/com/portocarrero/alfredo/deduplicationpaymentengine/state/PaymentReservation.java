package com.portocarrero.alfredo.deduplicationpaymentengine.state;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentDecisionResponse;

public record PaymentReservation(
      PaymentDecisionResponse response,
      PaymentRecord record,
      boolean shouldProcess
) {
}
