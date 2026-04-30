# Payment De-Duplication Engine

Spring Boot 3.3 / Java 21 REST service for detecting duplicate payment attempts during checkout retries. State is intentionally in-memory for the timed challenge and isolated behind `PaymentStateStore` so Redis, a database, or a distributed lock service can replace it without changing the API layer.

## Run

```bash
./mvnw test
./mvnw spring-boot:run
```

Profiles are split by environment:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
./mvnw test -Dspring.profiles.active=test
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```

## API Demo

Allowed original:

```bash
curl -s -X POST http://localhost:8080/api/payments/evaluate \
  -H 'Content-Type: application/json' \
  -d '{
    "requestId": "demo-1",
    "customerId": "customer-123",
    "orderId": "order-900",
    "amount": 250.00,
    "currency": "THB",
    "merchantId": "merchant-bkk",
    "paymentMethod": "CREDIT_CARD",
    "timestamp": "2026-04-30T10:00:00Z",
    "processorStatus": "SUCCEEDED"
  }'
```

Blocked duplicate:

```bash
curl -s -X POST http://localhost:8080/api/payments/evaluate \
  -H 'Content-Type: application/json' \
  -d '{
    "requestId": "demo-2",
    "customerId": "customer-123",
    "orderId": "order-900",
    "amount": 250.00,
    "currency": "THB",
    "merchantId": "merchant-bkk",
    "paymentMethod": "CREDIT_CARD",
    "timestamp": "2026-04-30T10:00:02Z",
    "processorStatus": "SUCCEEDED"
  }'
```

Batch JSON:

```bash
curl -s -X POST http://localhost:8080/api/payments/batch \
  -H 'Content-Type: application/json' \
  -d '{"payments":[
    {"requestId":"batch-1","customerId":"customer-a","orderId":"order-a","amount":99.90,"currency":"THB","merchantId":"merchant-bkk","paymentMethod":"E_WALLET","timestamp":"2026-04-30T10:00:00Z","processorStatus":"SUCCEEDED"},
    {"requestId":"batch-2","customerId":"customer-a","orderId":"order-a","amount":99.90,"currency":"THB","merchantId":"merchant-bkk","paymentMethod":"E_WALLET","timestamp":"2026-04-30T10:00:04Z","processorStatus":"SUCCEEDED"}
  ]}'
```

CSV/TXT import:

```bash
curl -s -X POST http://localhost:8080/api/payments/import \
  -F 'file=@src/test/resources/datasets/payments-demo.csv'
```

Metrics:

```bash
curl -s http://localhost:8080/api/payments/metrics
curl -s http://localhost:8080/api/payments/attempts
```

## Design Notes

Fingerprinting is order-aware: `customerId + merchantId + orderId + normalized amount + currency + paymentMethod`. Request id and timestamp are excluded so network retries collide; order id is included to avoid blocking legitimate same-customer, same-amount purchases placed close together. Amounts use `BigDecimal.stripTrailingZeros()`, currency is uppercased, and the canonical string is hashed with SHA-256.

Duplicate lookup is O(1) against a `ConcurrentHashMap<PaymentFingerprint, PaymentRecord>`. The in-memory store uses optimistic conditional map operations (`putIfAbsent`, `replace(expected, newValue)`, `remove(expected)`) instead of coarse locks. Contention is limited to the same fingerprint; unrelated payment attempts proceed concurrently. Tests use Java 21 virtual threads to pressure simultaneous duplicate requests. The attempt log and counters use concurrent collections/atomics and are bounded by configuration to avoid unbounded memory growth.

Status handling is explicit. `PENDING` duplicates return payment-in-progress. `SUCCEEDED` duplicates return the original success. `TIMED_OUT` duplicates are blocked because the processor outcome is uncertain. `FAILED` originals are treated as definitively uncharged and allow a retry, replacing the active record. Expired records are replaced as new originals and a scheduled cleanup removes stale entries.

This is a single-node challenge implementation. Production load across multiple application instances requires moving `PaymentStateStore` to shared atomic state, for example Redis `SET NX PX`, a database unique key plus TTL cleanup, or a dedicated idempotency service. `PaymentProcessorClient` is the PSP boundary where timeouts, retries, and a real circuit breaker such as Resilience4j should wrap outbound processor calls. Security in this version focuses on OWASP-aligned input validation, multipart limits, sanitized error responses, and avoiding sensitive payload logging; authentication is left as a TODO for an API gateway or Spring Security filter.

## Dataset

`src/test/resources/datasets/payments-demo.csv` contains 500 records over a two-hour window:

- 55 double-click duplicate pairs within 2-4 seconds.
- 35 page-refresh duplicate pairs within 30-60 seconds.
- 25 slow retry groups spread over 90-150 seconds.
- Legitimate same-customer, same-amount purchases with different order ids.
- Same amount across different customers and same customer with different amounts.
- Credit card, e-wallet, bank transfer, and cash voucher methods across THB, USD, SGD, and VND.

## Complexity

- Single request evaluation: O(1) average time, O(1) additional space.
- Batch/import evaluation: O(n) over submitted rows.
- Cleanup: O(active fingerprints), scheduled and non-blocking for request paths except conditional removal per expired key.
