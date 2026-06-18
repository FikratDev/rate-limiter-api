# Rate Limiter API

Token-bucket rate limiter as a standalone Spring Boot service backed by Redis. Exposes a simple HTTP API that any upstream service can call to check and consume rate limit tokens.

## What it does

- `POST /api/rate-limit/check` — check if a client has tokens remaining (non-consuming)
- `POST /api/rate-limit/consume` — consume one token; returns remaining count and retry-after if exhausted
- `DELETE /api/rate-limit/{clientId}` — reset the bucket for a client (admin use)
- Buckets are stored in Redis with TTL — no DB needed
- Configurable capacity and refill rate per client or globally

```
Upstream Service → POST /api/rate-limit/consume?clientId=user-42
                          │
                          ▼
                    Redis (token bucket)
                          │
                    ┌─────┴─────┐
                  allowed    exhausted
                  (200 OK)  (429 Too Many Requests)
```

## Stack

| Layer | Tech |
|---|---|
| API | Java 21, Spring Boot 3.3 |
| Storage | Redis 7 |
| Docs | Swagger UI (`/swagger-ui.html`) |
| Infra | Docker Compose |

## Quick start

```bash
docker compose up --build
```

API at `http://localhost:8080` · Swagger at `http://localhost:8080/swagger-ui.html`

## API

### Consume a token
```bash
curl -X POST "http://localhost:8080/api/rate-limit/consume?clientId=user-42"
```
```json
{
  "clientId": "user-42",
  "allowed": true,
  "remaining": 9,
  "resetAfterSeconds": 60
}
```

### Exhausted response
```json
{
  "clientId": "user-42",
  "allowed": false,
  "remaining": 0,
  "resetAfterSeconds": 43
}
```

### Check without consuming
```bash
curl -X POST "http://localhost:8080/api/rate-limit/check?clientId=user-42"
```

### Reset a client
```bash
curl -X DELETE "http://localhost:8080/api/rate-limit/user-42"
```

## Configuration

```yaml
rate-limiter:
  capacity: 10        # max tokens per bucket
  refill-rate: 10     # tokens added per window
  window-seconds: 60  # refill window in seconds
```

## Design notes

**Token bucket algorithm** — each client gets a fixed capacity bucket. Tokens are consumed on each request. The bucket refills fully after the window expires (Redis TTL handles this automatically).

**Redis as state store** — bucket state is a single Redis hash per client. Lua scripting ensures atomic check-and-decrement — no race conditions under concurrent load.

**Stateless service** — the rate limiter itself holds no state. Any number of instances can run behind a load balancer and share the same Redis.
