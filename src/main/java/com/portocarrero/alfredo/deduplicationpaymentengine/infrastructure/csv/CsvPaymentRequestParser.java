package com.portocarrero.alfredo.deduplicationpaymentengine.infrastructure.csv;

import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.PaymentRequest;
import com.portocarrero.alfredo.deduplicationpaymentengine.api.dto.RowError;
import com.portocarrero.alfredo.deduplicationpaymentengine.config.PaymentDeduplicationProperties;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentMethod;
import com.portocarrero.alfredo.deduplicationpaymentengine.domain.PaymentStatus;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class CsvPaymentRequestParser {
   private static final List<String> REQUIRED_COLUMNS = List.of(
         "request_id",
         "customer_id",
         "order_id",
         "amount",
         "currency",
         "merchant_id",
         "payment_method",
         "timestamp");
   private final PaymentDeduplicationProperties properties;
   private final Validator validator;

   public CsvPaymentRequestParser(PaymentDeduplicationProperties properties, Validator validator) {
      this.properties = properties;
      this.validator = validator;
   }

   /**
    * Parses challenge CSV/TXT rows into validated payment commands while isolating malformed rows.
    * This intentionally accepts only simple comma-delimited rows. Quoted commas and escaped quotes
    * are rejected as row errors instead of adding parser dependencies for this challenge.
    */
   public CsvPaymentImportResult parse(MultipartFile file) {
      if (file == null || file.isEmpty()) {
         throw new IllegalArgumentException("file must not be empty");
      }

      var payments = new ArrayList<PaymentRequest>();
      var errors = new ArrayList<RowError>();

      try (var reader = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
         var headerLine = reader.readLine();
         if (headerLine == null || headerLine.isBlank()) {
            throw new IllegalArgumentException("file must include a header row");
         }
         validateLineLength(1, headerLine);

         var header = headerIndexes(headerLine);
         validateRequiredColumns(header);
         validateColumnLimit(header.size());

         String line;
         var rowNumber = 1;
         var dataRows = 0;
         while ((line = reader.readLine()) != null) {
            rowNumber++;
            if (line.isBlank()) {
               continue;
            }
            dataRows++;
            if (dataRows > properties.csvImport().maxRows()) {
               throw new IllegalArgumentException("file exceeds max rows of " + properties.csvImport().maxRows());
            }
            try {
               validateLineLength(rowNumber, line);
               payments.add(parseRow(line, header));
            }
            catch (RuntimeException ex) {
               errors.add(new RowError(rowNumber, ex.getMessage()));
            }
         }
      }
      catch (IOException ex) {
         throw new IllegalArgumentException("file could not be read");
      }

      return new CsvPaymentImportResult(payments, errors);
   }

   private Map<String, Integer> headerIndexes(String headerLine) {
      var columns = headerLine.split(",", -1);
      var indexes = new HashMap<String, Integer>();
      for (var index = 0; index < columns.length; index++) {
         indexes.put(normalize(columns[index]), index);
      }
      return indexes;
   }

   private void validateColumnLimit(int columnCount) {
      if (columnCount > properties.csvImport().maxColumns()) {
         throw new IllegalArgumentException("file exceeds max columns of " + properties.csvImport().maxColumns());
      }
   }

   private void validateRequiredColumns(Map<String, Integer> header) {
      var missing = REQUIRED_COLUMNS.stream()
            .filter(column -> !header.containsKey(column))
            .toList();
      if (!missing.isEmpty()) {
         throw new IllegalArgumentException("missing required columns: " + String.join(", ", missing));
      }
   }

   private PaymentRequest parseRow(String line, Map<String, Integer> header) {
      var columns = line.split(",", -1);
      if (columns.length > header.size()) {
         throw new IllegalArgumentException("unexpected column count; quoted commas are not supported");
      }
      var request = new PaymentRequest(
            required(columns, header, "request_id"),
            required(columns, header, "customer_id"),
            required(columns, header, "order_id"),
            new BigDecimal(required(columns, header, "amount")),
            required(columns, header, "currency").toUpperCase(Locale.ROOT),
            required(columns, header, "merchant_id"),
            enumValue(PaymentMethod.class, required(columns, header, "payment_method")),
            Instant.parse(required(columns, header, "timestamp")),
            optionalEnum(PaymentStatus.class, optional(columns, header, "processor_status")));
      validateRequest(request);
      return request;
   }

   private void validateLineLength(int rowNumber, String line) {
      if (line.length() > properties.csvImport().maxLineLength()) {
         throw new IllegalArgumentException(
               "row %d exceeds max line length of %d"
                     .formatted(rowNumber, properties.csvImport().maxLineLength()));
      }
   }

   private void validateRequest(PaymentRequest request) {
      var violations = validator.validate(request);
      if (!violations.isEmpty()) {
         var details = violations.stream()
               .map(violation -> "%s %s".formatted(violation.getPropertyPath(), violation.getMessage()))
               .sorted()
               .toList();
         throw new IllegalArgumentException(String.join("; ", details));
      }
   }

   private String required(String[] columns, Map<String, Integer> header, String name) {
      var value = optional(columns, header, name);
      if (value == null || value.isBlank()) {
         throw new IllegalArgumentException(name + " is required");
      }
      return value.trim();
   }

   private String optional(String[] columns, Map<String, Integer> header, String name) {
      var index = header.get(name);
      if (index == null || index >= columns.length) {
         return null;
      }
      return columns[index].trim();
   }

   private <E extends Enum<E>> E enumValue(Class<E> type, String value) {
      return Enum.valueOf(type, normalizeEnum(value));
   }

   private <E extends Enum<E>> E optionalEnum(Class<E> type, String value) {
      if (value == null || value.isBlank()) {
         return null;
      }
      return enumValue(type, value);
   }

   private String normalize(String value) {
      return value.trim().toLowerCase(Locale.ROOT).replace("-", "_").replace(" ", "_");
   }

   private String normalizeEnum(String value) {
      return value.trim().toUpperCase(Locale.ROOT).replace("-", "_").replace(" ", "_");
   }
}
