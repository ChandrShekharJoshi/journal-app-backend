# JournalFlow

**Author & Maintainer:** Chandra Shekhar Joshi

JournalFlow is a Java 21 and Spring Boot 3 REST API for secure personal journal management.

[![CI](https://github.com/ChandrShekharJoshi/journal-app-backend/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/ChandrShekharJoshi/journal-app-backend/actions/workflows/ci.yml)
[![CodeQL](https://github.com/ChandrShekharJoshi/journal-app-backend/actions/workflows/codeql.yml/badge.svg?branch=main)](https://github.com/ChandrShekharJoshi/journal-app-backend/actions/workflows/codeql.yml)

## Technology

- Java 21 LTS
- Spring Boot 3.5.7
- Spring Security + JWT
- Spring Data MongoDB
- Spring Data Redis
- SpringDoc OpenAPI
- Spring Boot Actuator
- Maven
- Docker and Docker Compose
- Java 21 virtual threads

## Architecture

```text
Client
  -> Controller
  -> Service
  -> Repository
  -> MongoDB

Security
  -> JWT Filter
  -> Spring Security
  -> Owner and role checks

Cache
  -> Redis
```

## API overview

| Area | Endpoints |
|---|---|
| Authentication | `POST /api/v1/auth/register`, `POST /api/v1/auth/login` |
| Session | `POST /api/v1/auth/refresh`, `POST /api/v1/auth/logout` |
| Journal | `POST /api/v1/journal/save`, `GET /api/v1/journal/entries?page=0&size=20`, `GET /api/v1/journal/search?keyword=...`, `GET /api/v1/journal/id/{id}`, `PUT /api/v1/journal/id/{id}`, `DELETE /api/v1/journal/id/{id}` |
| Users | `GET /api/v1/user/all`, `POST /api/v1/user/save`, `PUT /api/v1/user/username/{username}` |
| Admin | `GET /api/v1/admin/test` |
| Health | `GET /api/v1/health`, `GET /actuator/health` |
| Documentation | `/swagger-ui.html`, `/v3/api-docs` |

Unversioned routes remain available as compatibility aliases. New clients should use `/api/v1`.

JWT requests must use:

```http
Authorization: Bearer <jwt>
```

Login returns an access token and refresh token:

```json
{
  "accessToken": "<short-lived JWT>",
  "refreshToken": "<rotating refresh token>",
  "expiresIn": 900
}
```

Refresh rotation:

```http
POST /api/v1/auth/refresh
Content-Type: application/json

{"refreshToken":"<refresh token>"}
```

Logout:

```http
POST /api/v1/auth/logout
Authorization: Bearer <access token>
Content-Type: application/json

{"refreshToken":"<refresh token>"}
```

## Local setup

### Prerequisites

- JDK 21
- Docker Desktop
- MongoDB and Redis, or Docker Compose

### Environment

Copy `.env.example` to `.env` and replace the placeholder JWT secret. Generate a key with:

```bash
openssl rand -base64 32
```

Required for production:

- `JWT_SECRET`
- `MONGODB_URI`
- `REDIS_HOST`
- `REDIS_PORT`

JWT secret must be a sufficiently strong Base64 or Base64URL HMAC key.
The application fails fast if the secret is missing, malformed, or decodes to fewer than 32 bytes.
Authentication registration and login are limited by client IP using Redis; configure
`AUTH_RATE_LIMIT_MAX_ATTEMPTS` and `AUTH_RATE_LIMIT_WINDOW` as needed.
Behind a reverse proxy, only trust client-IP forwarding configured by that trusted proxy;
the application rate-limits using the connection's remote address.
Activate the `prod` Spring profile in production to disable Swagger/OpenAPI and restrict Actuator exposure.

### Run with Docker Compose

```bash
docker compose up --build
```

Application: `http://localhost:8080`

Health: `http://localhost:8080/actuator/health`

Swagger: `http://localhost:8080/swagger-ui.html`

### Run locally

Start MongoDB and Redis, then:

```bash
export JWT_SECRET="$(openssl rand -base64 32)"
./mvnw spring-boot:run
```

Windows:

```powershell
$env:JWT_SECRET = 'paste-a-generated-base64-key-here'
.\mvnw.cmd spring-boot:run
```

Spring Boot does not automatically load `.env`; export the required values in the shell.
Docker Compose reads `.env` automatically.

## Tests

```bash
./mvnw clean test
```

Windows:

```powershell
.\mvnw.cmd clean test
```

The suite uses Testcontainers to run MongoDB and Redis for integration tests. Docker must be available when running `clean test`.

## CI and security checks

GitHub Actions runs the following checks:

- Java 21 Maven verification, including the Testcontainers suite.
- A Docker image build to verify container packaging; CI does not publish or deploy the image.
- CodeQL static analysis on pull requests, `main`, `dev`, and weekly.
- Dependency review on pull requests; high-severity dependency changes fail the check.
- Dependabot update proposals for Maven, Docker, and GitHub Actions dependencies.

Failed test reports are retained as a short-lived workflow artifact. CI workflows use
read-only permissions unless a security scanner needs its explicitly scoped permission.

## Security model

- Public registration creates only `USER` role.
- Passwords are stored using BCrypt.
- Journal operations require authentication.
- Journal operations use the authenticated username and verify entry ownership.
- Admin routes require `ROLE_ADMIN`.
- JWT is stateless and must be sent using the Authorization header.
- Access tokens expire after 15 minutes.
- Refresh tokens are stored only in hashed form and rotate on every refresh.
- Refresh rotation is an atomic MongoDB update, so concurrent reuse cannot issue multiple replacement tokens.
- Login and registration have Redis-backed per-client rate limits.
- Journal cache failures are logged and bypassed; MongoDB remains the source of truth.
- Journal list queries have a compound owner/date index.
- `/api/v1` is the canonical API prefix; old routes remain compatible.

## Production checklist

- Configure and rotate a unique production JWT secret.
- Configure rate-limit and cache-failure alerting for the production environment.
- Add centralized audit logging.
- Deploy behind HTTPS with an API gateway or reverse proxy.
- Set `SPRING_PROFILES_ACTIVE=prod` in production.

## Repository governance

- `.github/CODEOWNERS` assigns review ownership to the maintainer.
- Public contributors can propose changes, but only repository maintainers decide whether to merge them.
- GitHub branch rules are configured in repository settings; workflow files alone do not block direct pushes.
- Recommended rules for `main` and `dev`: require pull requests, require the Java 21 and CodeQL checks, and block branch deletion and force pushes.
- Verify the active rules under **Settings → Rules → Rulesets** before relying on them.
- CI builds artifacts but does not publish releases, push container images, or deploy.
