# Finance Dashboard Backend

A Spring Boot 3 backend for a fintech-style finance dashboard structured using a  feature-based structure with JWT security, method-level authorization, auditing, caching, async cache warm-up, idempotency support, multi-currency records, pagination, and observability.

 # Key Capabilities

- **JWT-based stateless authentication** instead of the mock `X-User-Email` header.
- **Method-level authorization** using `@PreAuthorize`, `@Secured`, and `@PostAuthorize`.
- **Hibernate Envers auditing** for financial records.
- **Database-level aggregation** using native SQL projections for dashboard metrics.
- **Idempotency support** for `POST /api/records` using an `Idempotency-Key` cache.
- **Multi-currency support** using ISO 4217 currency codes, with validation aligned to JSR 354 concepts (BigDecimal-based implementation).
- **Pagination** for record listing.
- **Caffeine caching** for users, records, dashboard summaries, and idempotency responses.
- **Async cache warm-up** after record mutations.
- **Actuator metrics and health endpoints**.
- **Package-by-feature structure** so the folders reflect business capabilities.
- **Pictorial HLD and LLD diagrams** in `docs/`.

## Architecture overview

The application follows a **feature-oriented architecture**:

- `common` contains cross-cutting concerns such as security, caching, exceptions, auditing, and bootstrap data.
- `features/auth` handles login and current-user introspection.
- `features/users` manages users, roles, and status.
- `features/records` manages financial entries, filtering, idempotency, and persistence.
- `features/analytics` handles dashboard summary APIs and cache warm-up.


## Request flow

### 1. Authentication flow

1. Client calls `POST /api/auth/login` with email and password.
2. `AuthService` validates credentials against the persisted user.
3. `JwtService` issues a signed JWT.
4. Client sends `Authorization: Bearer <token>` on every protected request.
5. `JwtAuthenticationFilter` validates the token, reloads the active user, and builds the Spring Security context.

### 2. Read flow

1. Controller receives the request.
2. Method security checks the caller role.
3. Service reads from Caffeine cache first where applicable.
4. If there is a cache miss, the repository queries H2.
5. Results are returned and cached.

### 3. Create / update / delete flow

1. Method security allows only the appropriate role.
2. For record creation, the controller accepts an `Idempotency-Key` header.
3. `IdempotencyService` checks the idempotency cache and serializes concurrent requests for the same key.
4. The service validates the currency using JSR 354 and persists the entity in H2.
5. Hibernate Envers captures the revision in the audit tables.
6. A cache invalidation event is published.
7. After the transaction commits, the listener clears stale caches and triggers an async warm-up of the dashboard summary cache.

## Data flow in detail

### Create record

`Client → JWT filter → Record controller → Idempotency service → FinancialRecordService → Money validation → JPA repository → H2`

After persistence:

`JPA repository → Envers audit row → Cache invalidation event → Cache listener → Async warm-up → Dashboard cache`

### Dashboard summary

`Client → JWT filter → Dashboard controller → DashboardService → Native aggregate queries / projections → Response`

The dashboard summary is **currency-scoped**. This avoids unsafe cross-currency netting and keeps totals mathematically correct.

## API summary

### Authentication

- `POST /api/auth/login`
- `GET /api/auth/me`

### Users

- `POST /api/users`
- `GET /api/users`
- `GET /api/users/{id}`
- `PUT /api/users/{id}`
- `PATCH /api/users/{id}/roles`
- `PATCH /api/users/{id}/status`

### Records

- `POST /api/records`
- `GET /api/records`
- `GET /api/records/{id}`
- `PUT /api/records/{id}`
- `DELETE /api/records/{id}`

### Dashboard

- `GET /api/dashboard/summary`

### Operational endpoints

- `GET /actuator/health`
- `GET /actuator/metrics`
- Swagger UI: `/swagger-ui.html`

## Seeded demo users

After startup, the H2 database is seeded with:

- `admin@example.com` / `Admin@123`
- `analyst@example.com` / `Analyst@123`
- `viewer@example.com` / `Viewer@123`

## Example requests

### Login

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@example.com","password":"Admin@123"}'
```

### Create record with idempotency

```bash
curl -X POST http://localhost:8080/api/records \
  -H 'Authorization: Bearer <token>' \
  -H 'Idempotency-Key: 7f4c9d8f-4d61-4a45-8d3f-1e4a1c9c8e71' \
  -H 'Content-Type: application/json' \
  -d '{
    "amount": 1200.50,
    "currencyCode": "INR",
    "type": "EXPENSE",
    "category": "Travel",
    "transactionDate": "2026-04-01",
    "notes": "Client visit"
  }'
```

### Dashboard summary

```bash
curl -H 'Authorization: Bearer <token>' \
  'http://localhost:8080/api/dashboard/summary?currencyCode=INR'
```

## Default security rules

- `VIEWER` can read dashboard summaries.
- `ANALYST` can read summaries and records.
- `ADMIN` can manage users and records.
- JWT authentication is stateless.
- Active user status is checked on every request, so disabling a user invalidates access immediately.



## Logging and traceability

The project now includes request-level and method-level logging:

- A request logging filter assigns a request correlation id and records every API request and response status.
- An AOP logging aspect traces controller and service execution time.
- Security, idempotency, cache invalidation, warm-up, and exception paths emit targeted log lines.
- Logs avoid printing passwords, JWTs, and full request bodies so sensitive financial data is not exposed.
- The console pattern includes the request correlation id for easier troubleshooting.

Recommended usage:

- `INFO` for lifecycle events and business milestones.
- `DEBUG` for cache hits, lookups, and method-level timing details.
- `WARN` for invalid input, security failures, and idempotency mismatches.
- `ERROR` for unexpected failures.

## Caching strategy

- `activeUserByEmail`: caches active users used by the security filter.
- `recordById`: caches record reads.
- `dashboardSummary`: caches read-heavy aggregates.
- `idempotencyResponses`: stores successful create responses for 24 hours.

Cache entries are invalidated after write transactions commit, which keeps the cache aligned with H2.

## Audit strategy

Financial records are marked with `@Audited`, which creates Envers revision rows for every update and delete. The revision listener stores the current username, giving a source-of-truth trail for compliance-style inspection.

/////////////////////////
## Trade-offs & Architectural Decisions

-  `Caching`: Caffeine (In-Process) vs. Redis (Distributed)
 - Decision: Caffeine for local, high-performance in-memory caching.
 - nReasoning: Redis is the industry standard for distributed systems, but introducing it would require external infrastructure (Docker / Sidecar). Caffeine offers sub-millisecond latency and near-zero configuration.
 - Future-Proofing: The caching layer is abstracted via Spring's @Cacheable abstraction. Transitioning to Redis requires only a dependency change and a configuration update — zero changes to business logic.
- `Persistence`: H2 (In-Memory) vs. PostgreSQL
 - Decision: H2 with file-based or memory-based profiles.
 - Reasoning: Ensures "Clone & Run" without requiring a local database setup.
 - Integrity: JPA Specifications and Native Projections generate standard-compliant SQL that can be ported to PostgreSQL or Oracle with minimal dialect adjustments.
- `Consistency`: Event-Driven Async Warm-Up
 - Decision: Cache invalidation is decoupled from the main transaction via @TransactionalEventListener.
 - Reasoning: Updating a cache inside a DB transaction is an anti-pattern — if the transaction rolls back after the cache is updated, the cache is poisoned with stale data.
 - Trade-off:  Introduces slight eventual consistency (a few milliseconds), while ensuring write latency remains unaffected by analytical recomputation.
- `Security`: Stateless JWT vs. Stateful Sessions
 - Decision: JWT (stateless) with a mandatory Active User check on every request.
 - Reasoning: Stateless JWT enables horizontal scaling without sticky-session requirements at the Load Balancer.
 - The Guardrail: A cached user-status lookup on every request mitigates the "static JWT" risk where a deleted user still holds a valid token. This combines the scalability of JWT with the control of a stateful session.
-  `Data Integrity`: BigDecimal & JSR-354
 - Decision: Double and Float are rejected for all monetary fields.
 - Reasoning: Financial systems cannot tolerate floating-point precision errors. BigDecimal combined with ISO-4217 currency validation ensures the system is mathematically sound and audit-ready.

////////////////////////
## Project structure

```text
src/main/java/com/example/financedashboard
├── common
│   ├── audit
│   ├── bootstrap
│   ├── config
│   ├── exception
│   ├── model
│   └── security
├── event
├── listener
├── features
│   ├── analytics
│   │   ├── dto
│   │   ├── service
│   │   └── web
│   ├── auth
│   │   ├── dto
│   │   ├── service
│   │   └── web
│   ├── records
│   │   ├── domain
│   │   ├── dto
│   │   ├── repository
│   │   │   └── projection
│   │   ├── service
│   │   └── web
│   └── users
│       ├── domain
│       ├── dto
│       ├── repository
│       ├── service
│       └── web
```

# How to Test
Quick test flow

1. Login using seeded admin credentials:
   POST /api/auth/login

2. Use the returned JWT to call:
   GET /api/auth/me

3. Create a financial record:
   POST /api/records (with Idempotency-Key header)

4. Fetch dashboard summary:
   GET /api/dashboard/summary?currencyCode=INR

5. Verify role-based access:
    - Viewer: can only access dashboard
    - Analyst: can access records + dashboard
    - Admin: full access
   
## Assumptions and trade-offs

- H2 is used as the persistence layer for simplicity and portability.
- Currency totals are computed per currency to avoid invalid cross-currency aggregation.
- Dynamic database-side filtering (similar to Querydsl) is implemented using Spring Data JPA Specifications, along with native projections for dashboard aggregation.
- JWT is signed with an application secret configured in `application.yml` for local development.

## Run locally

```bash
mvn spring-boot:run
```

Then open:

- Swagger: `http://localhost:8080/swagger-ui.html`
- H2 Console: `http://localhost:8080/h2-console`
- Actuator Health: `http://localhost:8080/actuator/health`


