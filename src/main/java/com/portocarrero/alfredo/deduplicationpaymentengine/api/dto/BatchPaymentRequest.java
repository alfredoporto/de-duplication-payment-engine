package com.portocarrero.alfredo.deduplicationpaymentengine.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BatchPaymentRequest(@NotEmpty List<@Valid PaymentRequest> payments) {
}
