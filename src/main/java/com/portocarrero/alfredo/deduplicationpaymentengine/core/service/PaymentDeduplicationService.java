package com.portocarrero.alfredo.deduplicationpaymentengine.core.service;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.BatchPaymentResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.DeduplicationDecision;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.MetricsResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentAttempt;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentDecisionResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.RowError;
import com.portocarrero.alfredo.deduplicationpaymentengine.core.port.PaymentProcessorClient;
import com.portocarrero.alfredo.deduplicationpaymentengine.core.port.PaymentStateStore;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;

@Service
public class PaymentDeduplicationService {
   private final PaymentProcessorClient processorClient;
   private final PaymentStateStore stateStore;
   private final Clock clock;

   public PaymentDeduplicationService(
         PaymentProcessorClient processorClient,
         PaymentStateStore stateStore,
         Clock clock
   ) {
      this.processorClient = processorClient;
      this.stateStore = stateStore;
      this.clock = clock;
   }

   public PaymentDecisionResponse evaluate(PaymentRequest request) {
      var reservation = stateStore.reserve(request, clock.instant());
      if (!reservation.shouldProcess()) {
         return reservation.response();
      }
      var status = processorClient.process(request);
      return stateStore.complete(reservation, status, clock.instant());
   }

   public BatchPaymentResponse evaluateBatch(List<PaymentRequest> requests, List<RowError> errors) {
      var results = requests.stream().map(this::evaluate).toList();
      return new BatchPaymentResponse(
            requests.size(),
            count(results, DeduplicationDecision.ALLOWED),
            count(results, DeduplicationDecision.BLOCKED_DUPLICATE),
            count(results, DeduplicationDecision.ALLOWED_RETRY),
            results,
            errors);
   }

   public List<PaymentAttempt> recentAttempts() {
      return stateStore.recentAttempts();
   }

   public MetricsResponse metrics() {
      return stateStore.metrics();
   }

   private long count(List<PaymentDecisionResponse> responses, DeduplicationDecision decision) {
      return responses.stream().filter(response -> response.decision() == decision).count();
   }
}
