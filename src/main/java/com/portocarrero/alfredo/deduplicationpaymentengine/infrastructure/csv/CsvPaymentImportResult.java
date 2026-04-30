package com.portocarrero.alfredo.deduplicationpaymentengine.infrastructure.csv;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.RowError;

import java.util.List;

public record CsvPaymentImportResult(List<PaymentRequest> payments, List<RowError> errors) {
}
