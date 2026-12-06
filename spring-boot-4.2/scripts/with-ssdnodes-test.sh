#!/usr/bin/env bash
# Load the disposable SSDNodes "test" tenant and map it to Spring Boot env vars.
# Secrets stay under ~/.secrets_home — never commit them.
#
# Redis ACL user "test" may only touch keys test:* — prefix is forced below.
# Postgres :5432 is not published on the host, so this activates profile
# remote-redis (H2 DB + vazquezulloa Redis).
#
# Usage (from spring-boot-4.2/):
#   ./scripts/with-ssdnodes-test.sh ./mvnw spring-boot:run
#   ./scripts/with-ssdnodes-test.sh curl -s http://localhost:8081/api/redis/ping
set -euo pipefail

SECRETS="${HOME}/.secrets_home/.ssdnodes-infra-test.sh"
if [[ ! -f "$SECRETS" ]]; then
  echo "Missing secrets file: $SECRETS" >&2
  exit 1
fi

# shellcheck disable=SC1090
set -a
source "$SECRETS"
set +a

: "${EXT_test_REDIS_PASSWORD:?EXT_test_REDIS_PASSWORD missing in $SECRETS}"

# Forced, not defaulted. A local Colima Redis leaves REDIS_HOST=localhost and
# REDIS_PORT=6380 in the shell, and inheriting those points the app at a port
# nothing listens on: Lettuce then fails with "Unable to connect to Redis".
export REDIS_HOST=208.87.133.190
export REDIS_PORT=6379
export REDIS_USER=test
export REDIS_PASSWORD="$EXT_test_REDIS_PASSWORD"
export TASKBOARD_REDIS_KEY_PREFIX="${TASKBOARD_REDIS_KEY_PREFIX:-test:}"

# H2 + remote Redis (see application-remote-redis.yml)
export SPRING_PROFILES_ACTIVE=remote-redis

# Same trap as Redis: a shell that once ran a local Kafka exports
# KAFKA_BROKERS=localhost:9092, and application.yml would honour it. Force the host.
export KAFKA_BROKERS=208.87.133.190:9092
# KAFKA_OPTS is for brokers (it points at kafka_server_jaas.conf); inheriting it into
# this client would fight the sasl.jaas.config in application.yml.
unset KAFKA_OPTS
# The tenant ACLs are prefix-scoped (topics, groups and transactional ids "test-*"),
# exactly like the Redis key prefix. The app's neutral defaults would be rejected with
# TopicAuthorizationException, so the names are forced here too.
export TASKBOARD_KAFKA_TOPIC="${TASKBOARD_KAFKA_TOPIC:-test-taskboard-task-events}"
export TASKBOARD_KAFKA_GROUP="${TASKBOARD_KAFKA_GROUP:-test-taskboard-events-logger}"

# Kept for when Postgres becomes reachable on the host
export PGUSER=test
export PGDATABASE=test
export PGPASSWORD="${EXT_test_POSTGRES_PASSWORD:-}"
export KAFKA_USERNAME=test
export KAFKA_PASSWORD="${EXT_test_KAFKA_PASSWORD:-}"

if [[ $# -eq 0 ]]; then
  echo "profile=$SPRING_PROFILES_ACTIVE"
  echo "REDIS_USER=$REDIS_USER REDIS_HOST=$REDIS_HOST:$REDIS_PORT prefix=$TASKBOARD_REDIS_KEY_PREFIX"
  exit 0
fi

exec "$@"
