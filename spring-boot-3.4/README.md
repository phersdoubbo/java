# Task Board

A **Task Board** REST API on Spring Boot 3.4: create, list, update and complete tasks,
cached in Redis, published to Kafka, with health checks and generated OpenAPI docs.

`Task` → create / list / update / complete → cached in Redis → events on Kafka →
health and OpenAPI docs.

## Requirements

- **JDK 21+** — the build targets the 21 LTS release and runs on newer JDKs
- **Maven 3.9+**, or just use the bundled wrapper (`./mvnw`)
- No local infrastructure: Postgres, Redis and Kafka are **hosted** on SSDNodes
  (`208.87.133.190`). There is no Docker Compose and nothing to install.
- Optional: [`mkcert`](https://github.com/FiloSottile/mkcert) if you want HTTPS on `:8080`.

Credentials are shell environment variables, never files in this repo:

```bash
source ~/.secrets_home/.ssdnodes-infra-test.sh   # disposable "test" tenant
```

`scripts/with-ssdnodes-test.sh` does that for you and forces the tenant-scoped
hosts, Redis key prefix (`test:`) and Kafka topic/group names (`test-*`).

## Run it

### Offline (H2, no Redis, no Kafka)

```bash
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
# → http://localhost:8081/api/hello   (local profile uses :8081)
```

### The normal path (HTTPS `:8080`, hosted Redis, optional Kafka)

```bash
./run.sh                        # watch mode: restarts on change (debounce 0.7 s)
./run.sh --once                 # one run, foreground
TASKBOARD_KAFKA_ENABLED=true ./run.sh
RESTART_DEBOUNCE=1.5 ./run.sh   # slower debounce
./run.sh ./mvnw test            # any command, with the same env + HTTPS certs
```

`run.sh` clears port 8080 first (a `mvn spring-boot:run` JVM often survives its; 8081 is left alone for spring-boot-4.2)
build process), trusts the local mkcert CA once, and re-runs the wrappers on every
restart so an edited secrets file or certificate is picked up.

## Tester suite

`tester.json` is the suite behind
[`https://vazquezulloa.com/tester/?suite=e138e201bda88d691a5ce010cac89c3b`](https://vazquezulloa.com/tester/?suite=e138e201bda88d691a5ce010cac89c3b)
and it targets **`https://localhost:8080`** — plain HTTP will not answer it.

The link serves the copy **stored on the tester service**; editing the file here changes
nothing until it is pushed. Push it with the tester API and the account key (in
`~/.secrets_home/.ssdnodes-infra-test.sh`):

```bash
( set -a; source "$HOME/.secrets_home/.ssdnodes-infra-test.sh"; set +a
  curl -sS -X POST https://vazquezulloa.com/api/tester/suites \
    -H "X-Api-Key: $TESTER_API_KEY" -H "Content-Type: application/json" \
    --data-binary @tester.json )
# → {"ok":true,"hash":"e138e201bda88d691a5ce010cac89c3b",...,"link":"/tester/?suite=e138e201..."}
```

`tester.json` keeps `id: taskboard-api`, and the link is an HMAC of that id, so this
overwrites the same suite: the response repeats the `hash`/`link`, `updatedAt` moves and
`createdAt` stays. A different `id` would mint a new link and leave the old one on the old
version. Dropping the file on the page while signed in does the same thing without the key.

The suite is a chain, not a list: it logs in, captures the token from `X-Auth-Token`, calls
`/api/auth/me` with it, then creates a task and reuses the captured `id` (and the `Location`
URL) for every later test. `/api/auth/*` exists only for that round trip — no other endpoint
reads the header, and the tokens live in memory, so a restart signs everyone out.

The page stores the run it just finished, so a refresh still shows the results and an agent can
read the same record instead of a browser:

```bash
( set -a; source "$HOME/.secrets_home/.ssdnodes-infra-test.sh"; set +a
  curl -sS -H "X-Api-Key: $TESTER_API_KEY" \
    "https://vazquezulloa.com/api/tester/suites/e138e201bda88d691a5ce010cac89c3b/runs/latest" \
    | jq '{savedAt, summary, failures}' )
```

`failures` lists each failing test with only the checks that broke (`expected` / `actual`); `404` means
the suite has not run since the store was added. Only the latest run is kept.

Any change to the contract has to be pushed, or the link keeps testing the previous one —
removing `taskboard.phase` from `/api/hello` is the current example: the stale suite still
expected a `phase` field, and only the upload made it green again. The format and the
recovery procedure are in `tools/ferTools/backend/tester/README.md`.

## Endpoints

| Method | Path | Notes |
|---|---|---|
| GET | `/api/hello` | app name + greeting |
| POST | `/api/auth/token` | demo sign-in (`ana` / `secret`) → token in the body **and** in `X-Auth-Token` |
| GET | `/api/auth/me` | needs `Authorization: Bearer <token>` · 401 otherwise |
| POST | `/api/tasks` | 201 + `Location` · a repeated title returns the existing task |
| GET | `/api/tasks` | `?status=TODO\|IN_PROGRESS\|DONE` · `page` / `size` / `sort` |
| GET | `/api/tasks/{id}` | cached in Redis (`tasks::<id>`) |
| PUT | `/api/tasks/{id}` | 409 on a duplicate title |
| POST | `/api/tasks/{id}/complete` | 200 · publishes `TaskCompleted` |
| DELETE | `/api/tasks/{id}` | 204 |
| GET | `/api/redis/ping` | hosted Redis round trip |
| POST | `/api/redis/counter` | Redis INCR counter |

## Errors

Every error — ours or Spring MVC's — answers `application/problem+json` (RFC 7807), so a
client parses one shape regardless of who rejected the request:

| Status | When |
|---|---|
| 400 | validation failure (blank title, oversized field), malformed JSON, unknown enum value |
| 401 | unknown demo credentials, or `/api/auth/me` without a live bearer token |
| 404 | unknown task id |
| 409 | an update would take another task's title |
| 500 | unexpected failure — no stack trace in the body |

`POST /api/tasks` returns `201` with a `Location` header pointing at the task. A repeated
title is not an error: the existing task is returned, so a retried request still gets a
usable id, and `Location` points at that existing resource.

Listing is capped at `size=100` (`spring.data.web.pageable.max-page-size`); larger requests
are clamped rather than rejected.

## Health and API docs

| Path | What |
|---|---|
| `/actuator/health` | overall status + components |
| `/actuator/health/readiness` · `/liveness` | probe groups |
| `/actuator/info` | app name from `info.app.*` |
| `/v3/api-docs` | OpenAPI 3 document (generated from the controllers) |
| `/swagger-ui.html` | Swagger UI |

`db` is always present. `redis` appears when Redis is not excluded
(default and `remote-redis` profiles). `kafka` appears **only** when
`TASKBOARD_KAFKA_ENABLED=true`, and its probe has a 2 s timeout so a dead broker reports
DOWN instead of hanging the endpoint:

```json
{"status":"DOWN","components":{"db":{"status":"UP"},"kafka":{"status":"DOWN","details":{"error":"TimeoutException: ..."}}}}
```

`management.endpoints.web.exposure.include` is limited to `health,info`; nothing else is
exposed.

## Configuration

| Variable | Default | Meaning |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | – | `local` (H2 + simple cache), `remote-redis` (H2 + hosted Redis), `test` |
| `SERVER_PORT` | `8080` (`8081` local) | HTTP port |
| `TASKBOARD_SSL_ENABLED` | `false` | set by `scripts/with-https.sh` |
| `TASKBOARD_DB_URL` / `PGUSER` / `PGPASSWORD` / `PGDATABASE` | hosted Postgres | default profile |
| `REDIS_HOST` / `REDIS_PORT` / `REDIS_USER` / `REDIS_PASSWORD` | hosted Redis | ACL user may only touch `test:*` |
| `TASKBOARD_REDIS_KEY_PREFIX` | `taskboard:` | `test:` in the test tenant |
| `TASKBOARD_KAFKA_ENABLED` | `false` | opens a broker connection only when `true` |
| `KAFKA_BROKERS` | `208.87.133.190:9092` | SASL/PLAIN |
| `KAFKA_USERNAME` / `KAFKA_PASSWORD` | – | broker credentials |
| `TASKBOARD_KAFKA_TOPIC` | `taskboard.task-events` | must be `test-*` for the test tenant |
| `TASKBOARD_KAFKA_GROUP` | `taskboard-events-logger` | same ACL rule |

`taskboard.greeting` is validated at startup: a profile that forgets it fails instead of
serving a blank message.

## Tests

```bash
./mvnw test
```

52 tests, all offline: H2 in memory, `spring.cache.type=simple`, Kafka explicitly
disabled in `application-test.yml` so no test ever opens a broker connection.

## Layout

```
src/main/java/com/example/taskboard/
  config/      properties, cache, CORS, Kafka wiring + health, OpenAPI
  domain/      Task model, statuses, domain exceptions
  messaging/   TaskEventPublisher seam, Kafka producer/consumer, event payload
  persistence/ JPA entity + repository
  service/     TaskService, title normalisation, Redis ping, events
  web/         controllers, DTOs, exception handler
src/main/resources/
  application*.yml        config + profiles
  db/migration/           Flyway migrations
scripts/                  HTTPS + secrets wrappers, tester-suite target guard
run.sh                    watch-mode runner
```
