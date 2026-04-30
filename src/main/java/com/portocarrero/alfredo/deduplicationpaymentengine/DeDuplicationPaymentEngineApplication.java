package com.portocarrero.alfredo.deduplicationpaymentengine;

import com.portocarrero.alfredo.deduplicationpaymentengine.config.PaymentDeduplicationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableConfigurationProperties(PaymentDeduplicationProperties.class)
@EnableScheduling
public class DeDuplicationPaymentEngineApplication {

   public static void main(String[] args) {
      SpringApplication.run(DeDuplicationPaymentEngineApplication.class, args);
   }

}
