# Project Conventions: Spring Boot 90-Minute Challenge

## Stack and Architecture (Vertical Slice)
* **Framework:** Spring Boot 3.2+ (Starter Web, Starter Validation).

* **Java 21 Features:** You MUST use `record` for all DTOs, Requests, and Responses. Use Pattern Matching (`switch`) where it simplifies the logic. Virtual Threads are implicitly enabled.

* **Data Layer:** **It is PROHIBITED to use Spring Data JPA, Hibernate, H2, or external databases.** State must be kept 100% in memory using thread-safe structures (e.g., `ConcurrentHashMap`).

* **Package Structure:** Keep everything as flat as possible. Use logical directories (`model`, `core`, `api`) within the same module to avoid navigation overhead in the IDE.

## Implementation Rules
* **Dependency Injection:** Use implicit constructor injection (do not use `@Autowired` on fields).

* **Early Validation:** Use `jakarta.validation` annotations (`@NotBlank`, `@Min`, `@NotNull`) in the `@RestController` layer to reject bad requests before they reach the business logic.

* **Immutability:** All entities in the payment and registration domain must be immutable after creation.

* **Error Handling:** Centralize exception handling using a single `@RestControllerAdvice` to return consistent HTTP responses (400, 409, 500).

## Code Success Criteria
* Ensure transactional safety (thread safety) in in-memory operations.

* * Avoid race conditions when verifying and updating simultaneous payment statuses.

* Complexity O(1) for duplicate payment verification.