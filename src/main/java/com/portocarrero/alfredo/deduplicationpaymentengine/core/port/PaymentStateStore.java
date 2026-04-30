package com.portocarrero.alfredo.deduplicationpaymentengine.core.port;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.MetricsResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentAttempt;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentDecisionResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentReservation;

import java.time.Instant;
import java.util.List;

public interface PaymentStateStore {
   PaymentReservation reserve(PaymentRequest request, Instant now);

   PaymentDecisionResponse complete(PaymentReservation reservation, PaymentStatus processedStatus, Instant now);

   default PaymentDecisionResponse evaluate(PaymentRequest request, PaymentStatus processedStatus, Instant now) {
      var reservation = reserve(request, now);
      if (!reservation.shouldProcess()) {
         return reservation.response();
      }
      return complete(reservation, processedStatus, now);
   }

   List<PaymentAttempt> recentAttempts();

   MetricsResponse metrics();

   int cleanupExpired(Instant now);
}
