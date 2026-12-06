# Task Board

A **Task Board** REST API on Spring Boot 4.2: create, list, update and complete tasks,
cached in Redis, published to Kafka, with health checks and generated OpenAPI docs.

`Task` → create / list / update / complete → cached in Redis → events on Kafka →
health and OpenAPI docs.

This folder is the Spring Boot 4.2 build. The API contract is the one the endpoints table
below documents; what Boot 4 requires — dependencies, auto-configuration coordinates and the
Jackson 3 migration — is in [Boot 4 migration notes](#boot-4-migration-notes).

## Requirements

- **JDK 17+** — Spring Boot 4 needs 17 minimum, and the build targets the 21 LTS release
- **Maven 3.9+**, or just use the bundled wrapper (`./mvnw`)
- No local infrastructure: Postgres, Redis and Kafka are **hosted** on SSDNodes
  (`208.87.133.190`). There is no Docker Compose and nothing to install.
- Optional: [`mkcert`](https://github.com/FiloSottile/mkcert) if you want HTTPS on `:8081`.
- **Port `:8081` in every profile**, so a second copy of the service never fights over a
  socket. Override it with `SERVER_PORT` if 8081 is taken.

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
# → http://localhost:8081/api/hello
```

### The normal path (HTTPS `:8081`, hosted Redis, optional Kafka)

```bash
./run.sh                        # watch mode: restarts on change (debounce 0.7 s)
./run.sh --once                 # one run, foreground
TASKBOARD_KAFKA_ENABLED=true ./run.sh
RESTART_DEBOUNCE=1.5 ./run.sh   # slower debounce
./run.sh ./mvnw test            # any command, with the same env + HTTPS certs
```

`run.sh` clears port 8081 first (a `mvn spring-boot:run` JVM often survives its
build process), trusts the local mkcert CA once, and re-runs the wrappers on every
restart so an edited secrets file or certificate is picked up.

## Tester suite

`tester.json` is the suite behind
[`https://vazquezulloa.com/tester/?suite=44b5d076811fb3c8b61821449170e534`](https://vazquezulloa.com/tester/?suite=44b5d076811fb3c8b61821449170e534)
and it targets **`https://localhost:8081`**. Plain HTTP will not answer it: the page calls the
endpoint over TLS, so start the service with `./run.sh` (or `scripts/with-https.sh`).

The link serves the copy **stored on the tester service**; editing the file here changes
nothing until it is pushed. Push it with the tester API and the account key (in
`~/.secrets_home/.ssdnodes-infra-test.sh`):

```bash
( set -a; source "$HOME/.secrets_home/.ssdnodes-infra-test.sh"; set +a
  curl -sS -X POST https://vazquezulloa.com/api/tester/suites \
    -H "X-Api-Key: $TESTER_API_KEY" -H "Content-Type: application/json" \
    --data-binary @tester.json )
# → {"ok":true,"hash":"44b5d076811fb3c8b61821449170e534",...,"link":"/tester/?suite=44b5d076..."}
```

`tester.json` keeps `id: taskboard-api-42`, and the link is an HMAC of that id, so this
overwrites the same suite: the response repeats the `hash`/`link`, `updatedAt` moves and
`createdAt` stays. A different `id` mints a new link and leaves the previous suite untouched,
which is why this build uses `taskboard-api-42` rather than reusing a generic id. Dropping the
file on the page while signed in does the same thing without the key.

The suite is a chain, not a list: it logs in, captures the token from `X-Auth-Token`, calls
`/api/auth/me` with it, then creates a task and reuses the captured `id` (and the `Location`
URL) for every later test. `/api/auth/*` exists only for that round trip — no other endpoint
reads the header, and the tokens live in memory, so a restart signs everyone out.

Two of its 21 tests exist for this build specifically: `/actuator/health` must report the `db`
component `UP` and `/v3/api-docs` must be an OpenAPI 3.x document, which is what proves the
Boot 4 auto-configuration (health module, springdoc 3) is wired rather than merely compiled.

The page stores the run it just finished, so a refresh still shows the results and an agent can
read the same record instead of a browser:

```bash
( set -a; source "$HOME/.secrets_home/.ssdnodes-infra-test.sh"; set +a
  curl -sS -H "X-Api-Key: $TESTER_API_KEY" \
    "https://vazquezulloa.com/api/tester/suites/44b5d076811fb3c8b61821449170e534/runs/latest" \
    | jq '{savedAt, summary, failures}' )
```

`failures` lists each failing test with only the checks that broke (`expected` / `actual`); `404` means
the suite has not run since the store was added. Only the latest run is kept.

Any change to the contract has to be pushed, or the link keeps testing the previous one. The
format and the recovery procedure are in `tools/ferTools/backend/tester/README.md`.

## Boot 4 migration notes

Everything below is what Spring Boot 4.2 requires to build, start and pass its tests.
Nothing in the controllers or the request/response contract changed.

| Change | Why |
|---|---|
| Parent `4.2.0` | Pinned to the 4.2 line; Boot 4 needs JDK 17+. |
| `spring-boot-starter-web` → `spring-boot-starter-webmvc` | Boot 4 modularized the starters and renamed the old one to match its module; the old name is deprecated. |
| `flyway-core` → `spring-boot-starter-flyway` | Boot 4 only auto-configures Flyway when the starter (the `spring-boot-flyway` module) is present, not from a bare jar. `flyway-database-postgresql` stays explicit for the dialect. |
| `spring-boot-webmvc-test` (test) | `@WebMvcTest` and `@AutoConfigureMockMvc` moved out of `spring-boot-test-autoconfigure` to `org.springframework.boot.webmvc.test.autoconfigure`. |
| `spring-boot-resttestclient` + `spring-boot-restclient` (test) | `TestRestTemplate` moved to `org.springframework.boot.resttestclient`, and `@SpringBootTest` no longer provides it — the integration tests now declare `@AutoConfigureTestRestTemplate`. The restclient module supplies the `RestTemplateBuilder` its auto-configuration needs. |
| Jackson 2 → Jackson 3 | Boot 4 defaults to Jackson 3 (`tools.jackson`), which is why `RedisCacheConfig` uses `JsonMapper`, a `BasicPolymorphicTypeValidator` and `GenericJacksonJsonRedisSerializer` instead of the Jackson 2 `ObjectMapper` and `GenericJackson2JsonRedisSerializer`. |
| `DefaultTyping.EVERYTHING` → `NON_FINAL_AND_RECORDS` | Jackson 3 dropped `EVERYTHING`; cached values are records, and this is the enum that keeps type ids for final record classes. |
| `org.springframework.boot.actuate.health.*` → `org.springframework.boot.health.contributor.*` | Actuator health became its own module with a new package. |
| `spring.autoconfigure.exclude` class names | `org.springframework.boot.autoconfigure.data.redis.Redis*AutoConfiguration` no longer exists; the `local` and `test` profiles exclude `org.springframework.boot.data.redis.autoconfigure.DataRedis*AutoConfiguration`. Until this changed, the excluded Redis health probe came back and `/actuator/health` answered 503. |
| kafka-clients pin removed | 4.2 manages the Kafka 4.x client, which already carries the `Subject.getSubject()` shim the explicit pin existed for. |
| springdoc `2.8.9` → `3.2.1` | springdoc 3.x is the Boot 4 line; `/v3/api-docs` now serves an OpenAPI **3.1.0** document. |

Two things to know when moving an existing environment:

- The Redis cache format changed with Jackson 3. Entries written in the Jackson 2 format do not
  deserialize here — the cache has a 10-minute TTL, so either wait it out or flush the
  `test:*` keys. Nothing is lost; the cache is not the source of truth.
- The Flyway migration file is untouched, so existing databases keep their checksums and
  need no `flyway repair`.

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
| `/v3/api-docs` | OpenAPI 3.1 document (generated from the controllers) |
| `/swagger-ui.html` | Swagger UI (302 to the UI resource) |

`db`, `diskSpace`, `ping`, `ssl`, `livenessState` and `readinessState` are always present.
`redis` appears when Redis is not excluded (default and `remote-redis` profiles). `kafka`
appears **only** when `TASKBOARD_KAFKA_ENABLED=true`, and its probe has a 2 s timeout so a
dead broker reports DOWN instead of hanging the endpoint:

```json
{"status":"DOWN","components":{"db":{"status":"UP"},"kafka":{"status":"DOWN","details":{"error":"TimeoutException: ..."}}}}
```

The hosted **test** tenant's Redis ACL user may run `PING` but not `INFO`, and the `redis`
component is built from `INFO`. Against that tenant the component therefore reads **DOWN** and
`/actuator/health` answers **503**, even though `/api/redis/ping` is 200 — the ACL, not this
app. Either point the app at a Redis user that may run `INFO`, or read `components.db.status`
when you only need to know the app and its database are up. The tester suite asserts the `db`
component for that reason.

The tester page is a public HTTPS origin calling `localhost`, so every response it reads needs
CORS headers. `CorsConfig` covers the MVC request mappings; Actuator answers on its own handler
mapping and never sees them, so `ActuatorCorsFilter` adds `Access-Control-Allow-Origin`, the
private-network flag Chrome preflights with, and answers the `OPTIONS` request itself. Without
that filter `/actuator/health` works in `curl` and fails in the browser with "Failed to fetch"
while every `/api` test passes.

`management.endpoints.web.exposure.include` is limited to `health,info`; nothing else is
exposed.

## Configuration

| Variable | Default | Meaning |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | – | `local` (H2 + simple cache), `remote-redis` (H2 + hosted Redis), `test` |
| `SERVER_PORT` | `8081` | HTTP port |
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
