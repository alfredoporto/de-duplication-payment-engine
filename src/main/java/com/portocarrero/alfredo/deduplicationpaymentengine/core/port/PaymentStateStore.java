package com.portocarrero.alfredo.deduplicationpaymentengine.core.port;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.MetricsResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentAttempt;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentDecisionResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;

import java.time.Instant;
import java.util.List;

public interface PaymentStateStore {
   PaymentDecisionResponse evaluate(PaymentRequest request, PaymentStatus processedStatus, Instant now);

   List<PaymentAttempt> recentAttempts();

   MetricsResponse metrics();

   int cleanupExpired(Instant now);
}
