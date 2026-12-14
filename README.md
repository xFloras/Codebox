# Codebox

![CI](https://github.com/xFloras/Codebox/actions/workflows/ci.yml/badge.svg)

A LeetCode-style platform for automatically judging algorithmic solutions. Users submit code, the system compiles it and runs it against test cases in an isolated container, and returns a verdict.

> **Status:** the full judging flow works end to end for Java submissions. Next: more languages and problem listing. See [Roadmap](#roadmap).

## Sandbox

Each submission runs in its own short-lived container (`runSubmission.sh`):

- no network (`--network none`)
- memory, CPU and process limits (`--memory`, `--cpus`, `--pids-limit 64`)
- all Linux capabilities dropped, `no-new-privileges`, read-only root filesystem
- runs as a non-root user, with a per-test timeout

## Tech stack

- **Java 21**, **Spring Boot** (Web, Data JPA, Security, Validation, AMQP)
- **PostgreSQL 16**
- **RabbitMQ** (judging queue with retries and a dead-letter queue)
- **JWT** authentication (Spring Security, stateless)
- **Docker** / **Docker Compose** (environment and sandbox)
- **JUnit 5** + **Testcontainers** (integration tests), **GitHub Actions** (CI)
- **springdoc-openapi** (Swagger UI)

## Features

- Registration and login with JWT, roles `USER` and `ADMIN`
- Problems with time and memory limits, fetched by id or slug
- Test cases managed by admins (create, update, delete, list)
- Submitting solutions and checking their status and per-test results
- Asynchronous judging in a sandbox, with TLE / MLE detection
- Request validation and centralized error handling (`ProblemDetail` responses)
- Full local environment started with a single `docker compose up`

## Getting started

### Requirements

- Docker with Docker Compose

### Run

```bash
git clone https://github.com/xFloras/Codebox
cd Codebox
cp example.env .env   # set SECURITY_JWT_SECRET_KEY
docker compose up -d --build
```

Services:

| Service    | URL / port                                             |
|------------|--------------------------------------------------------|
| API        | http://localhost:8080                                  |
| Swagger UI | http://localhost:8080/swagger-ui/index.html            |
| PostgreSQL | localhost:5432                                         |
| RabbitMQ   | localhost:5672 (management UI: http://localhost:15672) |

> The app container mounts `/var/run/docker.sock` so it can start sandbox containers. This gives it control over the host's Docker, so run it only locally.

### Configuration

Defaults for local development are defined in `docker-compose.yaml` and `application.yaml`. Override them with environment variables (for example in `.env`, made from `example.env`):

| Variable                  | Default            |
|---------------------------|--------------------|
| `POSTGRES_DB`             | `codebox_db`       |
| `POSTGRES_USER`           | `codebox_user`     |
| `POSTGRES_PASSWORD`       | `codebox_password` |
| `RABBITMQ_USER`           | `guest`            |
| `RABBITMQ_PASSWORD`       | `guest`            |
| `APP_PORT`                | `8080`             |
| `SECURITY_JWT_SECRET_KEY` | none, required     |

The defaults are demo values only. Set your own values for any non-local use.

### Run the API from the IDE

Start only the infrastructure and run the Spring Boot application locally:

```bash
docker compose up -d postgres rabbitmq
```

### Run the tests

Tests start PostgreSQL and RabbitMQ in containers (Testcontainers), so only Docker is needed:

```bash
./mvnw verify
```


### Example

```bash
# register
curl -X POST http://localhost:8080/api/auth/signup \
  -H "Content-Type: application/json" \
  -d '{"username":"test123","email":"test@example.com","password":"testowe123"}'

# log in
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"test123","password":"testowe123"}'

# create a problem (admin token from the login response)
curl -X POST http://localhost:8080/api/problems \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
        "slug": "two-sum",
        "title": "Two Sum",
        "description": "Return indices of two numbers that add up to target.",
        "difficulty": "EASY",
        "timeLimitMs": 2000,
        "memoryLimitMb": 256
      }'
```

## Security notes

- Passwords are stored as hashes (BCrypt); the role of a new account is always assigned server-side.
- Running untrusted code is the hardest part of this project. The sandbox uses per-submission containers with resource limits, no network and a hard timeout. For production use, stronger isolation (for example gVisor or Firecracker) would be required, and the worker should not have access to the host's Docker socket.

## Roadmap

- [x] Project setup, Docker Compose (PostgreSQL, RabbitMQ, application)
- [x] JWT authentication and registration
- [x] Problem entity, create and fetch endpoints
- [x] Admin-only access for problem management
- [x] Test cases and submissions (entities, endpoints, statuses)
- [x] RabbitMQ producer and worker (retries, dead-letter queue)
- [x] Sandboxed code execution with TLE/MLE limits
- [x] Integration tests (Testcontainers) and CI (GitHub Actions)
- [ ] Support for multiple languages
- [ ] Problem listing with filtering and pagination

## License

MIT
