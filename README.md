# fw-common

[← FoodWise platform overview](https://github.com/tapok332/foodwise-platform)

Shared library for the [FoodWise](https://github.com/tapok332/foodwise-platform) food-rescue marketplace. Compiled as a plain JAR and consumed by every microservice in the monorepo.

![Java 25](https://img.shields.io/badge/Java-25-blue) ![Spring Boot 4.0.5](https://img.shields.io/badge/Spring%20Boot-4.0.5-brightgreen) ![Shared Library](https://img.shields.io/badge/type-shared%20library-orange)

---

## Overview

In a monorepo of 8 microservices (auth, profile, store, surprise-box, cart, order, payment, favorites) the same concerns appear everywhere: token propagation, Kafka serde, money arithmetic, error shaping. Duplicating them per-service guarantees drift; centralising them in a shared library enforces a single implementation.

A strict **boundary policy** defines what belongs here and what does not:

| Belongs in fw-common | Does NOT belong |
|---|---|
| Cross-cutting infrastructure (filters, serde, tracing) | Business logic of any single domain |
| Shared wire contracts (DTOs, event envelope, error envelope) | JPA entities or service-specific repositories |
| Money Value Object and Jackson 3 / Kafka serialisers | Feature flags or service-specific configuration |
| Kafka reliability plumbing (DLT error handler) | Any bean that requires a running Spring context at library compile time |

Every change to fw-common affects all 8 downstream services simultaneously. Spring Boot starters are declared `compileOnly` — each service brings its own runtime; fw-common itself produces only a plain JAR (`bootJar.enabled = false`, `jar.enabled = true`).

---

## What's Inside

### Security filters (`common.security`)

| Class | Purpose |
|---|---|
| `XUserHeadersAuthFilter` | Reads `X-User-Id` (UUID) and `X-User-Roles` (CSV) set by the API gateway after JWT validation; builds a `PreAuthenticatedAuthenticationToken` and populates the `SecurityContext`. Downstream services get `@PreAuthorize` / `hasRole()` for free without touching JWT themselves. Skips `/internal/**` and `/actuator/**`. |
| `InternalAuthFilter` | Guards `/internal/**` endpoints used for service-to-service calls by verifying `X-Internal-Token`. Returns `403` on mismatch. Passes all `/actuator/**` paths through for K8s probe traffic. |

### Money Value Object (`common.money`)

See the dedicated section below.

### Kafka plumbing (`common.kafka`)

| Class | Purpose |
|---|---|
| `KafkaConsumerConfig` (abstract) | Base consumer config: manual commit (`MANUAL_IMMEDIATE`), concurrency 3, `JsonDeserializer<DomainEvent>` with `setUseTypeHeaders(false)` — consumers are decoupled from producer-supplied `__TypeId__` headers. Each service subclasses and provides `getBootstrapServers()` / `getGroupId()`. |
| `KafkaProducerConfig` | Shared producer config with `JsonSerializer`. |
| `KafkaErrorHandlerConfig` | Shared DLT error handler — see dedicated section below. |

### Exception handling (`common.exception`)

`GlobalExceptionHandler` (`@RestControllerAdvice`) maps exceptions to consistent HTTP responses across all services:

- `FoodWiseException` → typed HTTP status from `FoodWiseErrorCode`
- `MethodArgumentNotValidException` → 400 with first field error message
- `HttpMessageNotReadableException` → 400, raw parser output is **not** echoed (prevents payload leakage)
- `AuthorizationDeniedException` / `AccessDeniedException` → 403
- `AuthenticationException` → 401
- `Exception` (catch-all) → 500 with generic message, full stack trace in server logs only

### Tracing (`common.tracing`)

`RequestIdFilter` runs at `HIGHEST_PRECEDENCE`. Reads `X-Request-Id` from the inbound request (gateway-propagated) or generates a UUIDv4. Puts it in SLF4J MDC under `requestId` and echoes it back in the response header. MDC is cleared in `finally` to prevent thread-local leakage on virtual threads.

### API envelope (`common.response`)

`ApiResponse<T>` — uniform success/error envelope:
```json
{ "success": true,  "data": { ... } }
{ "success": false, "error": { "code": "NOT_FOUND", "message": "..." } }
```

`PagingResponse<T>` wraps paginated lists with page metadata. Internal service-to-service endpoints use bare typed responses (no envelope).

### Internal DTO contracts (`common.dto.internal`)

Seven typed records used by RestClients for service-to-service calls, eliminating `Map.class` deserialization:

`InternalStoreDto`, `InternalMenuItemDto`, `InternalLocationDto`, `InternalSurpriseBoxDto`, `InternalProfileDto`, `InternalUserInfoDto`, `InternalPaymentIntentDto`.

The no-envelope rule: internal controllers return the DTO directly; consumers use `ParameterizedTypeReference<InternalXxxDto>`.

### Domain events (`common.event`)

`DomainEvent<T>` — unified Kafka message envelope with `eventId`, `eventType`, `timestamp`, `source`, `correlationId`, and a generic `payload`. Topic name constants are centralised in `EventTopics`. Typed payload records (e.g. `OrderCreatedPayload`, `PaymentCompletedPayload`) live in `common.event.payload`.

### Validation (`common.validation`)

`@SafeUrl` — Bean Validation constraint that blocks XSS / open-redirect / data-exfiltration URL schemes (`javascript:`, `data:`, `file:`, `vbscript:`, protocol-relative `//`) while allowing `https://`, optionally `http://`, and optionally root-relative `/` paths. Configurable via `allowHttp` and `allowRelative` attributes.

### Outbox + idempotency (`common.outbox`, `common.idempotency`)

`OutboxPublisher` polls unpublished outbox rows every 500 ms and sends them as `DomainEvent` to Kafka — transactional write and Kafka publish are decoupled to survive broker restarts.

`IdempotentConsumer` deduplicates Kafka messages via a `processed_events` table with a UNIQUE constraint on `event_id`; `DataIntegrityViolationException` on concurrent insert is the idempotency signal.

### JWT utilities (`common.jwt`)

`JwtProvider` / `JwtUtils` / `JwtFilter` — used by `fw-auth-service` to issue and validate tokens. Other services do not validate JWT directly; they trust the gateway-injected headers.

---

## Money Value Object

**Why this matters:** without a dedicated money type, a BigDecimal field in a REST request body carrying `"price": 300.00` (UAH major units) would be passed directly to Stripe's API expecting minor units (kopecks). The resulting charge is 100× too high. `Money` makes the unit boundary a compile-time concern.

```
Money.ofMinor(30000, Currency.getInstance("UAH"))  // 300.00 UAH in kopecks
Money.ofMajor(new BigDecimal("300.00"), UAH)        // same, from user input
money.amountMinor()                                 // → 30000  (what Stripe receives)
money.toMajor()                                     // → 300.00 (what the UI renders)
```

Key design decisions:

- **`long amountMinor`** as canonical internal representation — no floating-point at any layer.
- **`java.util.Currency` (ISO-4217)** carries `getDefaultFractionDigits()` so `ofMajor` / `toMajor` are currency-aware (JPY has 0 fraction digits; UAH/USD have 2).
- **`@Embeddable` record** — JPA embeds `amount_minor` + `currency_code` as two columns; `CurrencyAttributeConverter` persists `Currency` as ISO code.
- **Jackson 3 module** (`MoneyJacksonModule`, registered via `MoneyJacksonConfig`): REST wire form is `{"amount":"300.00","currency":"UAH"}` — human-readable major units with explicit currency. Registered automatically because `MoneyJacksonConfig` lives in `kh.karazin.foodwise.common`, which is part of every service's `scanBasePackages`.
- **Kafka path** uses the same Jackson mapper through the same module; no separate serde needed.
- **`Math.addExact` / `Math.multiplyExact`** on `plus()` / `times()` — overflow throws `ArithmeticException` rather than silently wrapping.

Covered by `MoneyTest`, `MoneyJacksonModuleTest`, `MoneyKafkaMapperTest`, `CurrencyAttributeConverterTest`.

---

## Kafka Error Handling

**The problem:** consumers in four services (surprise-box, cart, order, payment) called `ack.acknowledge()` in a `finally` block — meaning a failed message was silently committed and lost.

**Solution — `KafkaErrorHandlerConfig`:**

```
Delivery attempt 1
  → fails
Exponential backoff: 1s → 2s → 4s (max 10s, max 3 retries)
  → still fails after attempt 3
DeadLetterPublishingRecoverer → <originalTopic>.DLT (same partition)
```

Services opt in with `@Import(KafkaErrorHandlerConfig.class)` and wire the resulting `DefaultErrorHandler` into their `ConcurrentKafkaListenerContainerFactory`.

**Non-retryable exceptions** (straight to DLT, no backoff): `DeserializationException`, `IllegalArgumentException`, `ValidationException`, `JsonParseException`, `NullPointerException`. These indicate a permanent data problem; retrying wastes throughput.

**Retryable:** `FoodWiseException` and everything else — downstream 5xx and DB pool exhaustion are transient.

An integration test (`KafkaErrorHandlerConfigIT`) verifies that a poison-pill message lands on the `.DLT` topic and the non-retryable path bypasses backoff.

---

## How Services Consume It

fw-common is not published to a Maven repository. In a monorepo pet-project, the trade-off favours simplicity over infrastructure overhead: services reference the compiled JAR directly.

**`build.gradle` in each service:**
```groovy
implementation files('../fw-common/build/libs/fw-common-0.0.1-SNAPSHOT-plain.jar')
```

All 8 services use this pattern: auth, profile, store, surprise-box, cart, order, payment, favorites.

**Build sequence:**
```bash
# 1. Build the library (produces the plain JAR, not a fat boot JAR)
cd fw-common && ./gradlew jar

# 2. Build any consuming service — it picks up the JAR from the relative path above
cd ../fw-order-service && ./gradlew bootJar
```

The library itself declares Spring starters as `compileOnly` — types are available at compile time, but each service provides its own runtime starter versions and avoids classpath duplication.

**Trade-off:** no semantic versioning, no binary compatibility checks between releases. Acceptable for a diploma-scale monorepo; a production library would be published to an internal Maven repository (Nexus / GitHub Packages) with SNAPSHOT + release coordinates.

---

## Testing

| Test class | What it covers |
|---|---|
| `SafeUrlValidatorTest` | Parameterised coverage of allowed/blocked URL schemes; `allowHttp=false` and `allowRelative=false` modes |
| `XUserHeadersAuthFilterTest` | Header parsing, UUID validation, role prefix application, skip paths |
| `InternalAuthFilterTest` | Token match, mismatch → 403, actuator passthrough |
| `RequestIdFilterTest` | Header propagation, UUID generation on missing header, MDC cleanup |
| `MoneyTest` | `ofMinor`, `ofMajor`, `plus`, `times`, overflow guards, currency mismatch |
| `MoneyJacksonModuleTest` | Round-trip serialisation of `{"amount":"300.00","currency":"UAH"}` |
| `MoneyKafkaMapperTest` | Money round-trip through Kafka-side ObjectMapper |
| `CurrencyAttributeConverterTest` | JPA converter: `Currency` ↔ ISO code string |
| `KafkaErrorHandlerConfigIT` | DLT routing via embedded Kafka; non-retryable path skips backoff |

Tests run with `./gradlew test`. The Kafka integration test uses `spring-kafka-test` (embedded broker); no Testcontainers dependency is required for fw-common itself.

