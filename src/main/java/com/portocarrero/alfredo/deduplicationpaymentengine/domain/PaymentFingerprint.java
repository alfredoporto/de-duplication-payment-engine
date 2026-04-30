package com.portocarrero.alfredo.deduplicationpaymentengine.domain;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

public record PaymentFingerprint(
      String value,
      String customerId,
      String merchantId,
      String orderId,
      BigDecimal amount,
      String currency,
      PaymentMethod paymentMethod
) {
   /**
    * Builds a stable order-aware SHA-256 fingerprint from normalized request dimensions.
    * Timestamps and request ids are intentionally excluded so retries collide in O(1).
    */
   public static PaymentFingerprint from(PaymentRequest request) {
      var canonicalAmount = request.amount().stripTrailingZeros();
      var normalizedCurrency = request.currency().trim().toUpperCase(Locale.ROOT);
      var canonical = String.join("|",
            request.customerId().trim(),
            request.merchantId().trim(),
            request.orderId().trim(),
            canonicalAmount.toPlainString(),
            normalizedCurrency,
            request.paymentMethod().name());

      return new PaymentFingerprint(
            sha256(canonical),
            request.customerId().trim(),
            request.merchantId().trim(),
            request.orderId().trim(),
            canonicalAmount,
            normalizedCurrency,
            request.paymentMethod());
   }

   private static String sha256(String value) {
      try {
         var digest = MessageDigest.getInstance("SHA-256");
         return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
      }
      catch (NoSuchAlgorithmException ex) {
         throw new IllegalStateException("SHA-256 algorithm is unavailable", ex);
      }
   }
}
