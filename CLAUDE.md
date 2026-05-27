# Memo Service — CLAUDE.md

## Service overview

Spring Boot 3.5 service responsible for CRUD operations on personal memos, with pagination and full-text search. Runs on port **8082**. Requires JDK 21. All endpoints require a valid RS256 JWT (issued by the Auth Service) in the `Authorization: Bearer <token>` header.

---

## Commands

```bash
# Build (skip tests)
./gradlew build -x test

# Run with H2 (no Docker needed)
./gradlew bootRun --args='--spring.profiles.active=h2'

# Run against PostgreSQL (requires docker-compose up)
./gradlew bootRun

# Run all tests (Testcontainers — needs Docker)
./gradlew test

# Run a single test class
./gradlew test --tests "com.lifememo.memo.MemoServiceApplicationTests"
```

---

## Local dev — two profiles

| Profile | Database | How to activate |
|---|---|---|
| *(default)* | PostgreSQL via `docker-compose.yml` | `./gradlew bootRun` |
| `h2` | In-memory H2 (MODE=PostgreSQL) | `--spring.profiles.active=h2` |

H2 console (h2 profile only): `http://localhost:8082/h2-console`
Swagger UI: `http://localhost:8082/swagger-ui.html`
OpenAPI spec: `http://localhost:8082/v3/api-docs`

Docker Compose maps PostgreSQL to **port 5433** (not 5432) to avoid conflicting with the Auth Service's database.

---

## Endpoints

All endpoints require `Authorization: Bearer <accessToken>` from the Auth Service.

| Method | Path | Request body | Response |
|---|---|---|---|
| GET | `/memos` | — (query params: `page`, `size`, `q`) | Paginated `MemoResponse` list |
| POST | `/memos` | `{ title?, body }` | `MemoResponse` (201) |
| GET | `/memos/{id}` | — | `MemoResponse` |
| PUT | `/memos/{id}` | `{ title?, body? }` | `MemoResponse` |
| DELETE | `/memos/{id}` | — | 204 No Content |

**`MemoResponse`:** `{ id, userId, title, body, createdAt, updatedAt }`

Query params for `GET /memos`:
- `page` — 0-based page number (default 0)
- `size` — page size (default 20)
- `q` — optional search term; matches against `title` and `body` (case-insensitive LIKE)

If `title` is omitted on create, it defaults to the first line of `body` (truncated at 100 chars).
Accessing a memo that belongs to another user returns 404 (not 403) to avoid leaking existence.

---

## Key files

```
src/main/java/com/lifememo/memo/
├── controller/MemoController.java           # all endpoints
├── service/
│   ├── MemoService.java                     # business logic
│   └── JwtService.java                      # RS256 token validation + claim extraction
├── config/
│   ├── SecurityConfig.java                  # Spring Security filter chain
│   ├── JwtConfig.java                       # RSA public key loading from env
│   └── JwtAuthFilter.java                   # Bearer token → SecurityContext
├── model/Memo.java                          # JPA entity
├── dto/                                     # request/response records
├── repository/MemoRepository.java           # Spring Data JPA + search query
└── exception/
    ├── GlobalExceptionHandler.java          # @RestControllerAdvice — all error mapping
    └── ErrorResponse.java                   # standard error envelope

src/main/resources/
├── application.yml                          # default (PostgreSQL) config
├── application-h2.yml                       # H2 override for local dev
└── db/changelog/                            # Liquibase migrations
    ├── db.changelog-master.xml
    └── changes/0001_init_schema.sql
```

---

## JWT setup

The service reads `JWT_PUBLIC_KEY` (Base64 DER, same format as the Auth Service's `JWT_PUBLIC_KEY`). If not set, a throwaway key pair is auto-generated on startup and both keys are logged — useful for standalone dev/testing.

To validate real tokens from the Auth Service, set `JWT_PUBLIC_KEY` to the public key printed by the Auth Service on startup (or the stable prod key).

```bash
# Copy the public key from the auth service log and set it here:
export JWT_PUBLIC_KEY="<Base64 DER from auth service log>"
./gradlew bootRun --args='--spring.profiles.active=h2'
```

---

## Helm chart

Located at `helm/`. Values files per environment in `helm/values/`.

| Environment | Values file | PostgreSQL |
|---|---|---|
| Docker Desktop | `values/docker-desktop.yaml` | Pod inside cluster (`postgresql.enabled=true`) |
| Staging | `values/staging.yaml` | External managed instance via `--set db.host=...` |
| Production | `values/production.yaml` | External managed instance via `--set db.host=...` |

Secrets (`db.password`, `jwt.publicKey`) are never stored in values files — injected at deploy time via `--set`.

---

## Conventions

- All domain exceptions (`ResourceNotFoundException`) are thrown from services and caught by `GlobalExceptionHandler` — controllers never build error responses themselves.
- Never expose stack traces in response bodies; log at ERROR/WARN level and return only the standard envelope.
- User isolation is enforced at the repository level using `findByIdAndUserId` — no memo is ever returned for the wrong user.
- The search query uses JPQL LIKE for H2/PG compatibility. For production scale, consider adding a PostgreSQL `tsvector` GIN index and a native query.
