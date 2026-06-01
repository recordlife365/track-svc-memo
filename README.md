# track-svc-memo — Memo Service

Personal memo CRUD microservice for LifeMemo. Handles creating, reading, updating, deleting, and searching memos. All endpoints require a JWT access token issued by the Auth Service.

- **Port:** 8082
- **Swagger UI:** http://localhost:8082/swagger-ui.html
- **Stack:** Spring Boot 3.5.0 · Java 21 · Gradle

---

## Prerequisites

| Tool | Version |
|------|---------|
| JDK | 21 |
| Docker | any recent (for PostgreSQL in integration tests / production mode) |

No global Gradle installation needed — the `./gradlew` wrapper downloads Gradle automatically on first run.

---

## Build

```bash
# Compile only
./gradlew compileJava

# Full build (skips tests)
./gradlew build -x test

# Full build including tests (requires Docker for Testcontainers)
./gradlew build
```

---

## Run Tests

### All tests
```bash
./gradlew test
```
> Requires Docker running — tests spin up a real PostgreSQL container via Testcontainers.

### Single test class
```bash
./gradlew test --tests "com.lifememo.memo.MemoServiceApplicationTests"
```

### Single test method
```bash
./gradlew test --tests "com.lifememo.memo.MemoServiceApplicationTests.contextLoads"
```

### Re-run tests even if nothing changed
```bash
./gradlew test --rerun
```

---

## Run the Application

### Local dev — H2 in-memory database (no Docker needed)

```bash
./gradlew bootRun --args='--spring.profiles.active=h2'
```

Data is lost on restart. Liquibase migrations still run so the schema is always up to date.

### Local dev — PostgreSQL database

```bash
# Start PostgreSQL (mapped to port 5433 to avoid conflict with auth service)
docker compose up -d

# Run the service
./gradlew bootRun
```

Default database connection (overridable via env vars):

| Env var | Default |
|---------|---------|
| `DB_HOST` | `localhost` |
| `DB_PORT` | `5433` |
| `DB_NAME` | `memo_db` |
| `DB_USER` | `memo_user` |
| `DB_PASSWORD` | `memo_pass` |

### JWT public key

The service validates RS256 JWTs using the Auth Service's public key. Set `JWT_PUBLIC_KEY` to the Base64 DER public key printed by the Auth Service on startup:

```bash
export JWT_PUBLIC_KEY="<Base64 DER from auth service log>"
./gradlew bootRun --args='--spring.profiles.active=h2'
```

If `JWT_PUBLIC_KEY` is not set, a throwaway key pair is auto-generated and both keys are logged. Tokens signed by the Auth Service will be **rejected** in this mode — use the throwaway private key to generate test tokens.

---

## Docker Compose

`docker-compose.yml` runs a single PostgreSQL 16 (Alpine) container for local development and integration testing.

| Setting | Value |
|---------|-------|
| Image | `postgres:16-alpine` |
| Database | `memo_db` |
| User / Password | `memo_user` / `memo_pass` |
| Host port | **5433** (mapped to container port 5432) |
| Data volume | `memo_postgres_data` (named, persists across restarts) |

Port 5433 is intentional — the Auth Service uses 5432, so this avoids a conflict when both services run locally at the same time.

### Common commands

```bash
# Start PostgreSQL in the background
docker compose up -d

# Tail logs
docker compose logs -f postgres

# Stop (data is preserved in the named volume)
docker compose down

# Stop and wipe all data (full reset)
docker compose down -v

# Check container health
docker compose ps
```

---

## API Reference

All responses follow the same error envelope on failure:
```json
{
  "timestamp": "2026-05-27T10:00:00Z",
  "status": 400,
  "error": "VALIDATION_ERROR",
  "message": "Request body contains invalid fields",
  "details": [{"field": "body", "issue": "must not be blank"}],
  "path": "/memos",
  "traceId": "a1b2c3d4..."
}
```

All endpoints require:
```
Authorization: Bearer <accessToken>
```

---

### List Memos

Returns a paginated list of the authenticated user's memos, ordered newest first.

```bash
curl -s "http://localhost:8082/memos?page=0&size=20" \
  -H "Authorization: Bearer $TOKEN" | jq
```

With search:
```bash
curl -s "http://localhost:8082/memos?q=meeting" \
  -H "Authorization: Bearer $TOKEN" | jq
```

**Response 200**
```json
{
  "content": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "userId": "123e4567-e89b-12d3-a456-426614174000",
      "title": "First memo",
      "body": "My first memo content",
      "createdAt": "2026-05-27T10:00:00Z",
      "updatedAt": "2026-05-27T10:00:00Z"
    }
  ],
  "totalElements": 1,
  "totalPages": 1,
  "size": 20,
  "number": 0
}
```

---

### Create Memo

```bash
curl -s -X POST http://localhost:8082/memos \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"My Memo","body":"Content of the memo"}' | jq
```

`title` is optional — defaults to the first line of `body` if omitted.

**Response 201**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "userId": "123e4567-e89b-12d3-a456-426614174000",
  "title": "My Memo",
  "body": "Content of the memo",
  "createdAt": "2026-05-27T10:00:00Z",
  "updatedAt": "2026-05-27T10:00:00Z"
}
```

---

### Get Memo

```bash
curl -s http://localhost:8082/memos/<id> \
  -H "Authorization: Bearer $TOKEN" | jq
```

Returns 404 if the memo does not exist or belongs to another user.

---

### Update Memo

```bash
curl -s -X PUT http://localhost:8082/memos/<id> \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"title":"Updated title","body":"Updated body"}' | jq
```

`title` and `body` are both optional. Omit a field to leave it unchanged.

---

### Delete Memo

```bash
curl -s -X DELETE http://localhost:8082/memos/<id> \
  -H "Authorization: Bearer $TOKEN"
```

**Response 204** — No Content

---

## GitHub Actions — Required Secrets

Configure these in GitHub under **Settings → Environments → production → Secrets**:

Images are pushed to **GitHub Container Registry (GHCR)** using the automatic `GITHUB_TOKEN`.

| Secret | Description |
|--------|-------------|
| `KUBECONFIG_PROD` | Base64-encoded kubeconfig (`base64 -i ~/.kube/prod.yaml \| tr -d '\n'`) |
| `DB_HOST_PROD` | PostgreSQL hostname for production |
| `DB_PASSWORD_PROD` | Database password for production |
| `JWT_PUBLIC_KEY_PROD` | RS256 public key in Base64 DER format (from auth service) |

---

## Deploy to Kubernetes (Helm)

### Prerequisites

| Tool | Notes |
|------|-------|
| `helm` | v3+ |
| `kubectl` | configured for the target cluster |
| Docker image | built and pushed to a registry |

---

### Docker Desktop (local Kubernetes)

PostgreSQL runs as a pod inside the cluster — no external database needed.

```bash
helm upgrade --install memo-service ./helm \
  -f ./helm/values/docker-desktop.yaml
```

---

### Production

```bash
helm upgrade --install memo-service ./helm \
  -f ./helm/values/production.yaml \
  --set image.tag=git-<SHA> \
  --set db.host=<managed-postgres-host> \
  --set db.password=<db-password> \
  --set jwt.publicKey=<base64-der-public-key>
```

> Swagger UI is disabled in production (`springdoc.swaggerUiEnabled: false`).

---

### Useful Helm commands

```bash
# Preview rendered templates without deploying
helm template memo-service ./helm -f ./helm/values/docker-desktop.yaml

# Check release status
helm status memo-service

# View migration job logs
kubectl logs -l app.kubernetes.io/component=db-migrate --tail=100

# Roll back to the previous release
helm rollback memo-service
```

---

## Port-Forward to Production (ad-hoc API testing)

```bash
kubectl port-forward service/memo-service-memo-service 8082:8082 -n memo
```

Then in another terminal:

```bash
TOKEN="<accessToken from auth service>"

# List memos
curl -s "http://localhost:8082/memos" \
  -H "Authorization: Bearer $TOKEN" | jq

# Create a memo
curl -s -X POST http://localhost:8082/memos \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"body":"Quick note from port-forward"}' | jq
```

---

## H2 Console (h2 profile only)

Browse the in-memory database at http://localhost:8082/h2-console

| Field | Value |
|-------|-------|
| JDBC URL | `jdbc:h2:mem:memo_db` |
| Username | `sa` |
| Password | *(leave blank)* |
