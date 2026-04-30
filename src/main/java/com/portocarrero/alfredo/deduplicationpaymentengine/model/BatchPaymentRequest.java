package com.portocarrero.alfredo.deduplicationpaymentengine.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BatchPaymentRequest(@NotEmpty List<@Valid PaymentRequest> payments) {
}
