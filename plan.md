# Production Implementation Plan: JournalFlow

**Date**: 2026-12-26
**Source**: Existing Journal App codebase and direct production-readiness requirements
**Target**: A portfolio-ready, production-style Spring Boot REST API

## Summary

`JournalFlow` ko tutorial-style package layout se ek secure, testable aur deployable backend platform mein restructure kiya jayega.

Core transformation:

```text
Current: Controller -> Service -> Repository -> MongoDB
Target:  API -> Application Service -> Domain Model -> Persistence Adapter
                         |
                     Redis / Docker / Observability
```

Requirements are labeled `REQ-001` onward and every implementation step maps to one or more requirements.

---

## Technical Context

**Language/Version**: Java 21 LTS, Spring Boot 3.5.7

**Primary Dependencies**:

- Spring Web
- Spring Security
- Spring Data MongoDB or Spring Data JPA, subject to REQ-010
- Spring Data Redis
- Bean Validation
- JJWT
- SpringDoc OpenAPI
- Lombok
- Micrometer/Actuator
- JUnit 5, Mockito, MockMvc, Testcontainers

**Storage**:

- Decision pending: MongoDB vs PostgreSQL
- MongoDB is the current storage and is suitable for the journal document model.
- PostgreSQL is preferred if transactional ownership, relational guarantees and stronger migration tooling become mandatory.
- The plan will introduce a repository gate before code migration: a final decision is made only after measuring query, transaction and hosting needs.

**Testing**:

- Canonical command: `mvnw test`
- Unit tests for services and security logic
- Spring slice/integration tests
- MongoDB/PostgreSQL Testcontainers
- Redis Testcontainers
- MockMvc API tests
- Docker Compose startup validation

**Target Platform**:

- Dockerized REST API
- Local Docker Compose
- Cloud-ready environment-variable configuration
- No browser frontend in the first implementation scope

**Performance Goals**:

- Journal entry retrieval should use Redis for cacheable hot reads.
- List APIs must paginate and sort.
- MongoDB/PostgreSQL queries used by list/search APIs must have supporting indexes.
- API should remain stateless and horizontally scalable.

**Constraints**:

- Public registration must create `USER`, never `ADMIN`.
- Passwords must remain BCrypt-encrypted.
- A user can only access, update or delete its own journal entries.
- Secrets must not be committed.
- Existing API behavior should be preserved unless intentionally versioned.

---

## Constitution Check

| Principle | Decision | Status |
|---|---|---|
| Security by default | JWT, BCrypt, owner checks and role checks remain mandatory | PASS |
| No secret leakage | `.env`/environment variables and secret-manager-ready configuration | PASS |
| Stateless API | Access/refresh tokens, no server-side HTTP session | PASS |
| Data ownership | Service-layer ownership checks on every journal operation | PASS |
| Traceability | Every implementation item maps to `REQ-XXX` | PASS |
| Testability | Database/cache integration uses Testcontainers | PASS |
| Incremental delivery | Authentication, foundation and journal API remain independently deployable | PASS |
| Infrastructure hygiene | Docker Compose and CI are required deliverables | PASS |

---

## Applied Guidelines

- **Guideline**: `guidelines`
- **Rules Used**: Technology lookup only
- **Result**: No framework migration guideline applies. This is a Spring Boot hardening/restructure, not a Struts 2, JSP or framework conversion.
- **Applicable project conventions**:
  - Spring-native configuration
  - DTO/domain/persistence separation
  - Testcontainers for external infrastructure
  - API status and exception consistency

---

## Implementation Steps

### Step 1: Cross-cutting repository hygiene and baseline

- **1.1 Reproducible build**: Establish JDK 17 and a clean Maven baseline.
- **1.2 Stale artifact cleanup**: Remove stale compiled output and enforce generated-artifact hygiene.
- **Requirements**: REQ-001, REQ-002
- **Description**:
  - Remove stale compiled output from source-controlled assumptions.
  - Establish a stable JDK 17 toolchain and enforce it in Maven.
  - Remove target/build artifacts from normal source workflow.
  - Confirm canonical test command and create a baseline result.

**Why**:
The current machine has mixed compiled classes and Java runtimes. Maven currently fails before tests because an old runtime is loading a newer class-file version. A clean baseline is required before code comparison is meaningful.

### Step 2: Cross-cutting configuration and secrets

- **2.1 Profile configuration**: Add dev/test/prod configuration and externalize infrastructure settings.
- **2.2 Startup secret validation**: Fail clearly when required secrets or endpoints are missing.
- **Requirements**: REQ-002, REQ-003
- **Description**:
  - Replace hardcoded JWT secrets and database/cache addresses.
  - Add `application-dev.yml`, `application-test.yml` and `application-prod.yml`.
  - Validate required configuration at startup.
  - Remove secrets from source and documentation.

**Why**:
Configuration should differ by environment; secrets should be injected, not committed.

### Step 3: Cross-cutting package and module restructure

- **3.1 Feature package boundary**: Introduce auth, user, journal and shared package boundaries.
- **Requirements**: REQ-004
- **Description**:
  - Move from controller/entity/repository/service package names to feature-oriented packages.
  - Keep shared cross-cutting concerns isolated.
  - Separate API models, domain models and persistence models if the storage migration requires it.

**Why**:
Feature packages keep auth, user and journal changes independent and make ownership boundaries visible.

### Step 4: [G1] Common API foundation

- **4.1 API versioning**: Route production APIs under `/api/v1`.
- **4.2 Error contract**: Provide consistent HTTP and JSON errors.
- **4.3 Request tracing**: Add correlation IDs and structured logs.
- **Requirements**: REQ-005, REQ-006
- **Description**:
  - Introduce `/api/v1` versioning.
  - Implement consistent success and error response shapes.
  - Extend validation handling with authentication, authorization and domain exceptions.
  - Add request correlation IDs and structured logs.

**Why**:
Clients need predictable status codes and error bodies. Correlation IDs simplify debugging in production.

### Step 5: [G2] Authentication foundation

- **5.1 Public authentication**: Preserve register/login with secure role assignment.
- **5.2 Refresh lifecycle**: Implement access/refresh JWT, rotation, logout and revocation.
- **5.3 Ownership consistency**: Fix username changes and cross-resource ownership behavior.
- **Requirements**: REQ-007, REQ-008
- **Description**:
  - Keep public register/login flows.
  - Add short-lived access tokens and refresh-token rotation.
  - Add logout and refresh-token revocation.
  - Preserve public registration's `USER` role restriction.
  - Fix username-update ownership and journal-owner consistency.

**Why**:
JWT-only stateless authentication is not complete for login revocation and long-lived sessions. Refresh token handling improves session security without making the API stateful.

### Step 6: [G3] Journal application core

- **6.1 Journal CRUD**: Centralize create/read/update/delete and owner authorization.
- **6.2 Search and pagination**: Add pagination, sorting, search and filters.
- **6.3 Journal metadata**: Add status, tags/categories and optional version history/soft delete.
- **Requirements**: REQ-009
- **Description**:
  - Implement create, read, update, delete and list operations.
  - Centralize owner resolution and authorization.
  - Add pagination, sorting, filtering and search.
  - Add tags, categories, mood and draft/published status.
  - Implement soft delete and entry version history.

**Why**:
The core domain should be the primary portfolio demonstration, not only generic CRUD.

### Step 7: [G4] Persistence design gate

- **7.1 Database decision**: Compare MongoDB and PostgreSQL against measured requirements.
- **7.2 Persistence adapter**: Implement one selected database behind the application repository boundary.
- **Requirements**: REQ-010
- **Description**:
  - Compare MongoDB and PostgreSQL against the final domain requirements.
  - Define transaction, ownership, search and migration tradeoffs.
  - Select one primary database.
  - Create migration scripts/schema/indexes.
  - Use the repository adapter pattern so journal/application services do not depend directly on MongoDB/JPA APIs.

**Why**:
MongoDB is currently used and is flexible for journal documents. PostgreSQL is stronger for transactional consistency and relational access control. The plan will not migrate without a measurable gate.

### Step 8: [G5] Redis and caching

- **8.1 Cache correctness**: Add user-aware cache keys and invalidation.
- **8.2 Abuse and temporary data**: Add Redis rate limiting and short-lived token storage.
- **Requirements**: REQ-011
- **Description**:
  - Cache single-entry and paginated list operations with user-specific keys.
  - Use cache invalidation on create/update/delete.
  - Add rate-limiting counters.
  - Store short-lived reset/refresh artifacts with TTL.
  - Configure Redis fallback or graceful degradation.

**Why**:
Redis should solve real read and abuse-control problems, not be an unused dependency.

### Step 9: [G6] Testing foundation

- **9.1 Test infrastructure**: Add unit, MockMvc and Testcontainers infrastructure.
- **9.2 Security test coverage**: Verify password, JWT, roles and ownership behavior.
- **Requirements**: REQ-012
- **Description**:
  - Replace database-dependent tests with isolated Testcontainers.
  - Add unit, security, MockMvc and integration test layers.
  - Test password hashing, ownership, JWT expiry and role authorization.
  - Add test data isolation and cleanup.

**Why**:
Tests must verify behavior without relying on developer machines or real production-like databases.

### Step 10: Cross-cutting observability and operations

- **10.1 Operational signals**: Add health, logs and metrics.
- **Requirements**: REQ-013
- **Description**:
  - Add `/actuator/health`, readiness and liveness endpoints.
  - Add structured logging and correlation IDs.
  - Add metrics for login, cache and journal operations.
  - Document local and production startup.

**Why**:
Production behavior must be observable, especially authentication failures and database/cache degradation.

### Step 11: Cross-cutting Docker and CI/CD

- **11.1 Container delivery**: Add Dockerfile and Docker Compose.
- **11.2 Automated delivery**: Add GitHub Actions build/test/Docker validation.
- **Requirements**: REQ-014
- **Description**:
  - Add Docker Compose for app, database and Redis.
  - Build a small production Docker image.
  - Add GitHub Actions build/test/docker validation.
  - Add a cloud deployment section and live deployment URL if hosting is available.

**Why**:
The project should demonstrate repeatable environment setup and CI-quality evidence.

### Step 12: Cross-cutting documentation and security polish

- **12.1 Architecture documentation**: Rewrite README and architecture documentation.
- **12.2 API documentation**: Configure Swagger and publish a Postman collection.
- **12.3 Security review**: Review secrets, dependencies and container configuration.
- **Requirements**: REQ-015
- **Description**:
  - Rewrite README with setup, architecture and tradeoffs.
  - Add architecture diagrams.
  - Configure Swagger bearer authentication and examples.
  - Add Postman collection.
  - Run dependency and secret review.

**Why**:
Recruiters and reviewers should understand the project without reading source code first.

---

## Project Structure

```text
journalApp/
└── journalApp/
    ├── pom.xml
    ├── Dockerfile
    ├── docker-compose.yml
    ├── README.md
    ├── plan.md
    ├── research.md
    ├── checkpoints/
    │   ├── spec-to-plan.yaml
    │   └── plan-to-tasks.yaml
    └── src/
        ├── main/
        │   ├── java/com/MoonCrest/journalApp/
        │   │   ├── JournalApplication.java
        │   │   ├── auth/
        │   │   │   ├── api/
        │   │   │   │   ├── AuthController.java
        │   │   │   │   └── dto/
        │   │   │   ├── application/
        │   │   │   │   └── AuthService.java
        │   │   │   └── security/
        │   │   │       ├── JwtService.java
        │   │   │       ├── JwtAuthenticationFilter.java
        │   │   │       └── RefreshTokenService.java
        │   │   ├── user/
        │   │   │   ├── api/
        │   │   │   ├── application/
        │   │   │   ├── domain/
        │   │   │   └── infrastructure/
        │   │   ├── journal/
        │   │   │   ├── api/
        │   │   │   │   ├── JournalEntryController.java
        │   │   │   │   └── dto/
        │   │   │   ├── application/
        │   │   │   │   └── JournalEntryService.java
        │   │   │   ├── domain/
        │   │   │   │   ├── JournalEntry.java
        │   │   │   │   └── JournalEntryStatus.java
        │   │   │   └── infrastructure/
        │   │   │       ├── cache/
        │   │   │       └── persistence/
        │   │   └── shared/
        │   │       ├── config/
        │   │       ├── exception/
        │   │       ├── logging/
        │   │       ├── observability/
        │   │       └── security/
        │   └── resources/
        │       ├── application.yml
        │       ├── application-dev.yml
        │       ├── application-test.yml
        │       └── application-prod.yml
        └── test/
            └── java/com/MoonCrest/journalApp/
                ├── auth/
                ├── journal/
                ├── security/
                └── shared/
```

---

## Testing Strategy

**appType**: REST API only

### Critical user journeys

1. Register unique user, login and access a protected journal endpoint.
2. Create an entry, cache/refresh it, update it and delete it.
3. Try to read/update another user's entry and receive `403` or `404`.
4. Login with invalid credentials and verify `401` JSON response.
5. Use refresh token, revoke/logout and verify old refresh token cannot be reused.

### primaryValidationStack

- Unit tests: JUnit 5 and Mockito
- Controller/security tests: `@WebMvcTest` and MockMvc
- Integration tests: `@SpringBootTest` plus Testcontainers
- API verification: Spring REST integration tests or RestAssured
- Database: real MongoDB or PostgreSQL container, depending on the database gate
- Cache: real Redis container

### fallbackMatrix

- `infra-tier`: Docker + Testcontainers primary; fallback to embedded/in-memory/database alternatives.
  - Prerequisite: Docker daemon.
  - PostgreSQL fallback: H2 is less reliable for PostgreSQL-specific indexes/types and is only acceptable for smoke logic.
  - MongoDB fallback: no in-memory MongoDB dependency is assumed until evaluated.
- `browser-tier`: Not primary because the app is API-only.
- API browser documentation: Swagger UI may be manually inspected; no Playwright is required.

**Environment requirements**:

- JDK 17
- Maven Wrapper
- Docker Desktop with a running daemon
- No Node.js requirement for the backend scope

**knownGaps**:

- Docker unavailable: database/cache behavior will lose real-container fidelity.
- H2 fallback: PostgreSQL-specific SQL, UUID, JSON and index behavior may differ.
- API-only scope: no browser interaction suite is required.

**Test data strategy**:

- Generate unique usernames and entry identifiers per test.
- Isolate test containers or schema/database names.
- Clean up via transaction rollback or teardown.
- Never rely on pre-existing developer database records.

**Acceptance criteria**:

- Canonical `mvnw test` completes with no stale JDK mismatch.
- At least all critical journeys pass.
- Security negative tests pass.
- Testcontainers dependencies start and stop without manual setup.
- Docker Compose app reaches `/actuator/health`.

**Validation review expectations**:

- Reports show real test counts and exit code.
- No test depends on localhost developer MongoDB/Redis.
- Security and ownership failures are covered.
- Docker startup and health evidence is recorded.
- Database selection is documented in `research.md`.

**Legacy test assets**:

- Discovered JUnit/Spring Boot tests:
  - `JournalApplicationTests`
  - `UserTests`
  - `UserTest1`
- Migration decision: `reuse-with-edits` for valid application-context intent, but tests requiring real local MongoDB must be rewritten or moved to Testcontainers.
- Password assertion in `UserTests` must be corrected because `saveEntry()` encrypts passwords.

**Unit/integration test infrastructure**:

- External database/cache: real container in integration tests.
- External mock boundary: none required until email/file provider features are implemented.
- Test base classes:
  - container lifecycle
  - unique test data
  - JWT/auth helpers
  - cleanup helpers
- Per-module skeletons:
  - auth startup test
  - journal startup test
  - user startup test
- Test execution rule:
  - Every implementation task must run relevant module tests.
  - `exit != 0` means the task is not complete.

---

## Implementation Tasks

### Phase 1: Setup

- [ ] T001 [Cross-cutting] [Plan:1.1] Verify JDK 17 and Maven Wrapper runtime in `pom.xml` and project configuration.
- [ ] T002 [Cross-cutting] [P] [Plan:1.1] Remove stale generated assumptions and run a clean build with `mvnw clean test`.
- [ ] T003 [Cross-cutting] [P] [Plan:11.2] Add `.gitignore`, environment templates and remove committed secret values.
- [ ] T004 [Cross-cutting] [Plan:7.1] Create `research.md` database comparison and add a final MongoDB/PostgreSQL decision gate.

**Checkpoint**: Clean build, stable JDK and database decision process are established.

### Phase 2: Foundational Infrastructure

- [ ] T005 [Cross-cutting] [Plan:2.1] Add profile-based configuration under `src/main/resources/application.yml`.
- [ ] T006 [Cross-cutting] [Plan:2.1,2.2] Externalize MongoDB, Redis and JWT settings through environment variables and fail startup clearly for missing required values.
- [ ] T007 [Cross-cutting] [Plan:4.1] Introduce `/api/v1` routing consistently across controllers.
- [ ] T008 [Cross-cutting] [Plan:4.2] Implement centralized API error response handling in `shared/exception/`.
- [ ] T009 [Cross-cutting] [Plan:4.3] Add request correlation IDs and structured application logging.
- [ ] T010 [Cross-cutting] [Plan:3.1] Create the feature-based package structure under `src/main/java/com/MoonCrest/journalApp/`.
- [ ] T011 [Cross-cutting] [Plan:10.1] Add Actuator health, liveness and readiness configuration.

**Checkpoint**: Configuration, package structure and shared API behavior are ready for feature implementation.

### Phase 3: P1 Authentication and Security

- [ ] T012 [G2] [US1] [Plan:5.1] Move registration and login APIs to `auth/api/AuthController.java`.
- [ ] T013 [G2] [US1] [Plan:5.1] Add Register/Login request/response DTO validation in `auth/api/dto/`.
- [ ] T014 [G2] [US1] [Plan:5.1] Implement public registration in `auth/application/AuthService.java` with forced `USER` role.
- [ ] T015 [G2] [US1] [Plan:5.2] Implement access JWT and refresh token generation in `auth/security/`.
- [ ] T016 [G2] [US1] [Plan:5.2] Add refresh, rotate and logout endpoints.
- [ ] T017 [G2] [US1] [Plan:5.2] Implement refresh-token revocation and expiry storage.
- [ ] T018 [G2] [US1] [Plan:5.3] Fix username-update ownership and journal-owner consistency in `user/application/` and `journal/application/`.
- [ ] T019 [G2] [US1] [Plan:5.3] Add security integration tests for `401`, `403`, public registration and role checks.

**Checkpoint**: Authentication, refresh lifecycle and ownership security are independently testable.

### Phase 4: P1 User and Journal Domain

- [ ] T020 [G3] [US2] [Plan:6.1] Create journal domain model and status model in `journal/domain/`.
- [ ] T021 [G3] [US2] [Plan:6.1] Implement create/read/update/delete operations in `journal/application/JournalEntryService.java`.
- [ ] T022 [G3] [US2] [Plan:6.1] Enforce owner checks for every journal entry operation.
- [ ] T023 [G3] [US2] [Plan:6.2] Add paginated, sorted journal list API and request parameters.
- [ ] T024 [G3] [US2] [Plan:6.2] Add title/content search and date/status/tag filtering.
- [ ] T025 [G3] [US2] [Plan:6.3] Implement soft delete and entry version history.
- [ ] T026 [G3] [US2] [Plan:6.3] Add journal API integration tests including cross-user negative cases.

**Checkpoint**: Core journal domain supports complete, owned and searchable operations.

### Phase 5: P1 Persistence and Redis

- [ ] T027 [G4] [Plan:7.1] Complete MongoDB/PostgreSQL decision in `research.md`.
- [ ] T028 [G4] [Plan:7.2] Implement selected persistence adapter and repository indexes/schema.
- [ ] T029 [G4] [Plan:7.2] Add Testcontainers integration tests for selected database.
- [ ] T030 [G5] [Plan:8.1] Configure Redis and user-aware cache keys.
- [ ] T031 [G5] [Plan:8.1] Add cache invalidation on journal create/update/delete.
- [ ] T032 [G5] [Plan:8.2] Add Redis-backed rate limiting and short-lived token storage.
- [ ] T033 [G5] [Plan:8.2] Add Redis fallback/degradation behavior and test degraded startup.

**Checkpoint**: Persistence, cache and rate-control behavior run in containers.

### Phase 6: P2 Testing, Operations and Delivery

- [ ] T034 [G6] [Plan:9.1] Refactor existing tests for isolated containers and remove direct local MongoDB assumptions.
- [ ] T035 [G6] [Plan:9.1] Correct password assertions to verify BCrypt rather than plaintext equality.
- [ ] T036 [G6] [Plan:9.2] Add unit, MockMvc and cross-user security test coverage.
- [ ] T037 [G6] [Plan:9.2] Add Docker Compose startup and health validation.
- [ ] T038 [Cross-cutting] [P] [Plan:10.1] Add metrics for authentication, cache and journal operations.
- [ ] T039 [Cross-cutting] [P] [Plan:11.1] Add production Docker Compose configuration.
- [ ] T040 [Cross-cutting] [P] [Plan:11.2] Add GitHub Actions build, test and Docker validation.
- [ ] T041 [Cross-cutting] [P] [Plan:12.1] Rewrite README with setup, architecture and database tradeoffs.
- [ ] T042 [Cross-cutting] [P] [Plan:12.2] Add Swagger bearer examples and Postman collection.
- [ ] T043 [Cross-cutting] [Plan:12.3] Run secret, dependency and Docker security review.
- [ ] T044 [Cross-cutting] [Plan:12.3] Record final validation evidence and known gaps.

**Checkpoint**: Project is deployable, documented and validated through repeatable commands.

---

## Incremental Delivery Strategy

1. Complete setup and database decision.
2. Complete configuration and shared API foundation.
3. Deploy MVP authentication and one secure journal CRUD flow.
4. Add pagination/search, cache and refresh-token lifecycle.
5. Complete Docker, CI, tests and documentation.
6. Add cloud deployment only after local/container evidence passes.

---

## Complexity Tracking

No constitution violations are expected. Refresh-token storage and feature-based restructuring add implementation complexity, but both improve the resume-level security and maintainability outcomes.

---

## Requirement Mapping

| REQ ID | Description | Plan Items | Implementation Evidence |
|---|---|---|---|
| REQ-001 | Reproducible Java build baseline | 1.1 | `pom.xml`, clean Maven build, JDK 17 configuration |
| REQ-002 | Secrets and environment configuration | 1.2, 2.1 | `application-*.yml`, environment template |
| REQ-003 | Secret-free source and docs | 2.1 | `.env.example`, README, configuration classes |
| REQ-004 | Feature-oriented package structure | 3.1 | `auth/`, `user/`, `journal/`, `shared/` |
| REQ-005 | Versioned REST API | 4.1 | `/api/v1/**` controllers |
| REQ-006 | Consistent errors and tracing | 4.2, 4.3 | shared exception/logging classes |
| REQ-007 | JWT login and public registration | 5.1 | `AuthController`, `AuthService`, `JwtService` |
| REQ-008 | Refresh/logout and secure roles | 5.2, 5.3 | refresh token service, security config |
| REQ-009 | Complete journal domain | 6.1, 6.2, 6.3 | journal controllers/domain/service |
| REQ-010 | Data storage decision and migration | 7.1, 7.2 | `research.md`, repository/persistence adapter |
| REQ-011 | Meaningful Redis usage | 8.1, 8.2 | cache, invalidation and rate limiting |
| REQ-012 | Isolated automated testing | 9.1, 9.2 | JUnit, MockMvc, Testcontainers |
| REQ-013 | Health and observability | 10.1 | Actuator, structured logs, metrics |
| REQ-014 | Docker and CI/CD | 11.1, 11.2 | Dockerfile, Compose, GitHub Actions |
| REQ-015 | Production documentation | 12.1, 12.2, 12.3 | README, Swagger, Postman, architecture |
