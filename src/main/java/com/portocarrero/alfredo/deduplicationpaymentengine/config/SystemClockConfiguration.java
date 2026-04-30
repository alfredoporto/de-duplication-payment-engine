package com.portocarrero.alfredo.deduplicationpaymentengine.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class SystemClockConfiguration {
   @Bean
   Clock clock() {
      return Clock.systemUTC();
   }
}
