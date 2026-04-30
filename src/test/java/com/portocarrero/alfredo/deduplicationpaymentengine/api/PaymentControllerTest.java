package com.portocarrero.alfredo.deduplicationpaymentengine.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentControllerTest {
   @Autowired
   private MockMvc mockMvc;

   @Test
   void rejectsInvalidSinglePaymentRequest() throws Exception {
      mockMvc.perform(post("/api/payments/evaluate")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                        {
                          "requestId": "",
                          "customerId": "customer-1",
                          "orderId": "order-1",
                          "amount": 10,
                          "currency": "THB",
                          "merchantId": "merchant-1",
                          "paymentMethod": "CREDIT_CARD",
                          "timestamp": "2026-04-30T10:00:00Z"
                        }
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Validation failed"));
   }

   @Test
   void rejectsInvalidCurrencyCode() throws Exception {
      mockMvc.perform(post("/api/payments/evaluate")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                        {
                          "requestId": "bad-currency",
                          "customerId": "customer-1",
                          "orderId": "order-1",
                          "amount": 10.00,
                          "currency": "thb",
                          "merchantId": "merchant-1",
                          "paymentMethod": "CREDIT_CARD",
                          "timestamp": "2026-04-30T10:00:00Z"
                        }
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Validation failed"));
   }

   @Test
   void rejectsExcessiveAmountScale() throws Exception {
      mockMvc.perform(post("/api/payments/evaluate")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                        {
                          "requestId": "bad-scale",
                          "customerId": "customer-1",
                          "orderId": "order-1",
                          "amount": 10.001,
                          "currency": "THB",
                          "merchantId": "merchant-1",
                          "paymentMethod": "CREDIT_CARD",
                          "timestamp": "2026-04-30T10:00:00Z"
                        }
                        """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Validation failed"));
   }

   @Test
   void evaluatesJsonBatch() throws Exception {
      mockMvc.perform(post("/api/payments/batch")
                  .contentType(MediaType.APPLICATION_JSON)
                  .content("""
                        {
                          "payments": [
                            {
                              "requestId": "batch-1",
                              "customerId": "customer-json",
                              "orderId": "order-json",
                              "amount": 99.90,
                              "currency": "THB",
                              "merchantId": "merchant-1",
                              "paymentMethod": "CREDIT_CARD",
                              "timestamp": "2026-04-30T10:00:00Z",
                              "processorStatus": "SUCCEEDED"
                            },
                            {
                              "requestId": "batch-2",
                              "customerId": "customer-json",
                              "orderId": "order-json",
                              "amount": 99.90,
                              "currency": "THB",
                              "merchantId": "merchant-1",
                              "paymentMethod": "CREDIT_CARD",
                              "timestamp": "2026-04-30T10:00:02Z",
                              "processorStatus": "SUCCEEDED"
                            }
                          ]
                        }
                        """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allowed").value(1))
            .andExpect(jsonPath("$.blocked").value(1));
   }

   @Test
   void importsMultipartCsvWithRowLevelErrors() throws Exception {
      var file = new MockMultipartFile(
            "file",
            "payments.csv",
            "text/csv",
            """
                  request_id,customer_id,order_id,amount,currency,merchant_id,payment_method,timestamp,processor_status
                  csv-1,customer-csv,order-csv,45.50,THB,merchant-1,E_WALLET,2026-04-30T10:00:00Z,SUCCEEDED
                  csv-2,customer-csv,order-csv,45.50,THB,merchant-1,E_WALLET,2026-04-30T10:00:04Z,SUCCEEDED
                  bad-row,customer-csv,order-csv,,THB,merchant-1,E_WALLET,2026-04-30T10:00:04Z,SUCCEEDED
                  bad-scale,customer-csv,order-csv-scale,45.501,THB,merchant-1,E_WALLET,2026-04-30T10:00:04Z,SUCCEEDED
                  """.getBytes());

      mockMvc.perform(multipart("/api/payments/import").file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.allowed").value(1))
            .andExpect(jsonPath("$.blocked").value(1))
            .andExpect(jsonPath("$.errors", hasSize(2)));
   }

   @Test
   void importsMultipartCsvWithLineLengthErrorAsRowError() throws Exception {
      var file = new MockMultipartFile(
            "file",
            "payments.csv",
            "text/csv",
            ("""
                  request_id,customer_id,order_id,amount,currency,merchant_id,payment_method,timestamp,processor_status
                  """ + "x".repeat(2_050)).getBytes());

      mockMvc.perform(multipart("/api/payments/import").file(file))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.total").value(0))
            .andExpect(jsonPath("$.errors", hasSize(1)));
   }
}
