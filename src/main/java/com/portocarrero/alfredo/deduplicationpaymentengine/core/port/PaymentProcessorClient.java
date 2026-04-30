package com.portocarrero.alfredo.deduplicationpaymentengine.core.port;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;

public interface PaymentProcessorClient {
   PaymentStatus process(PaymentRequest request);
}
