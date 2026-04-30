package com.portocarrero.alfredo.deduplicationpaymentengine.api;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.BatchPaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.BatchPaymentResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.MetricsResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentDecisionResponse;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.core.service.PaymentDeduplicationService;
import com.portocarrero.alfredo.deduplicationpaymentengine.state.PaymentAttempt;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
   private final PaymentDeduplicationService paymentDeduplicationService;

   public PaymentController(PaymentDeduplicationService paymentDeduplicationService) {
      this.paymentDeduplicationService = paymentDeduplicationService;
   }

   @PostMapping("/evaluate")
   public PaymentDecisionResponse evaluate(@Valid @RequestBody PaymentRequest request) {
      return paymentDeduplicationService.evaluate(request);
   }

   @PostMapping("/batch")
   public BatchPaymentResponse batch(@Valid @RequestBody BatchPaymentRequest request) {
      return paymentDeduplicationService.evaluateBatch(request.payments(), List.of());
   }

   @GetMapping("/attempts")
   public List<PaymentAttempt> recentAttempts() {
      return paymentDeduplicationService.recentAttempts();
   }

   @GetMapping("/metrics")
   public MetricsResponse metrics() {
      return paymentDeduplicationService.metrics();
   }
}
