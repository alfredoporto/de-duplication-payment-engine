package com.portocarrero.alfredo.deduplicationpaymentengine.api.dto;

import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentMethod;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentRequest(
      @NotBlank String requestId,
      @NotBlank String customerId,
      @NotBlank String orderId,
      @NotNull @DecimalMin("0.01") BigDecimal amount,
      @NotBlank String currency,
      @NotBlank String merchantId,
      @NotNull PaymentMethod paymentMethod,
      @NotNull Instant timestamp,
      PaymentStatus processorStatus
) {
}
