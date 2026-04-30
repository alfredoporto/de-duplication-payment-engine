package com.portocarrero.alfredo.deduplicationpaymentengine.infrastructure.psp;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.core.port.PaymentProcessorClient;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;
import org.springframework.stereotype.Component;

@Component
public class StubPaymentProcessorClient implements PaymentProcessorClient {
   @Override
   public PaymentStatus process(PaymentRequest request) {
      return request.processorStatus() == null ? PaymentStatus.PENDING : request.processorStatus();
   }
}
