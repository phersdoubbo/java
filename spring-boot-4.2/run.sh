#!/usr/bin/env bash
# One-click runner for the Task Board: serves https://localhost:8081, which is what
# the stored tester suite targets, and restarts the app when the sources change.
#
#   ./run.sh                 watch src/ and pom.xml, restart on change
#   ./run.sh --once          start once and stay in the foreground
#   ./run.sh <command...>    run something else once with the same environment
#
# RESTART_DEBOUNCE=0.7       seconds of quiet required before a restart
#
# Three things are easy to get wrong by hand, so they happen here:
#   1. a stale JVM holding 8081, which would leave the old server answering against the
#      new build's tester link (only 8081 is ever freed, never another port)
#   2. an untrusted mkcert CA, which makes the browser reject the certificate
#   3. TASKBOARD_SSL_ENABLED, which the IDE run buttons do not set
set -euo pipefail

APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$APP_DIR"

DEBOUNCE="${RESTART_DEBOUNCE:-0.7}"
TESTER_URL="https://vazquezulloa.com/tester/?suite=44b5d076811fb3c8b61821449170e534"
APP_READY_URL="https://localhost:8081/api/hello"
RESTART_COUNT=0

WATCH=1
if [[ $# -gt 0 ]]; then
  case "$1" in
    --once) WATCH=0; shift ;;
    --watch|-w) WATCH=1; shift ;;
    *) WATCH=0 ;;
  esac
fi
CMD=("$@")
if [[ ${#CMD[@]} -eq 0 ]]; then
  CMD=(./mvnw spring-boot:run)
fi

OPEN_TESTER=0
if [[ "${CMD[1]:-}" == "spring-boot:run" ]]; then
  case "${CMD[0]:-}" in
    mvn|./mvnw|mvnw) OPEN_TESTER=1 ;;
  esac
fi

open_tester_when_ready() {
  if ! command -v open >/dev/null 2>&1; then
    echo "warning: macOS 'open' command not found; open $TESTER_URL manually" >&2
    return
  fi

  for _ in {1..90}; do
    if curl --insecure --silent --fail --connect-timeout 1 --max-time 2 \
      "$APP_READY_URL" >/dev/null 2>&1; then
      open "$TESTER_URL"
      return
    fi
    sleep 1
  done

  echo "warning: app did not become ready; open $TESTER_URL manually" >&2
}

print_restart_stamp() {
  RESTART_COUNT=$((RESTART_COUNT + 1))
  printf '\n'
  printf '============================================================\n'
  printf '  APP START / RESTART #%06d\n' "$RESTART_COUNT"
  printf '  %s\n' "$(date '+%Y-%m-%d %H:%M:%S %Z')"
  printf '============================================================\n\n'
}

# ─── 1. free the ports this app uses ────────────────────────────────────────────
free_ports() {
  local port pids
  for port in 8081; do
    pids="$(lsof -ti:"$port" 2>/dev/null || true)"
    if [[ -n "$pids" ]]; then
      echo "stopping process on :$port ($pids)"
      # shellcheck disable=SC2086
      kill $pids 2>/dev/null || true
    fi
  done
  # Give Tomcat a moment to release the socket before the new JVM binds it.
  for port in 8081; do
    for _ in 1 2 3 4 5 6 7 8 9 10; do
      lsof -ti:"$port" >/dev/null 2>&1 || break
      sleep 0.3
    done
  done
}

# ─── 2. trust the local CA once ─────────────────────────────────────────────────
trust_ca() {
  export CAROOT="$APP_DIR/.certs/ca"
  if [[ ! -f "$APP_DIR/.certs/.ca-trusted" ]]; then
    echo "trusting the local mkcert CA (asks for your password once)"
    if mkcert -install; then
      touch "$APP_DIR/.certs/.ca-trusted"
    else
      echo "warning: CA not trusted — the browser will reject https://localhost" >&2
    fi
  fi
}

trust_ca

# ─── 3. one-shot: hand the terminal to the app ──────────────────────────────────
if [[ "$WATCH" -eq 0 ]]; then
  free_ports
  if [[ "$OPEN_TESTER" -eq 1 ]]; then
    print_restart_stamp
    open_tester_when_ready &
  fi
  exec "$APP_DIR/scripts/with-https.sh" "$APP_DIR/scripts/with-ssdnodes-test.sh" "${CMD[@]}"
fi

# ─── 4. watch mode: restart on change, after a quiet period ─────────────────────
# No fswatch/entr on this machine, so poll a cheap snapshot of modification times.
# Every restart re-runs the wrappers, which is how an edited secrets file or a
# changed cert is picked up without touching this script.
STAT_CMD=(stat -f '%m %N')
if ! "${STAT_CMD[@]}" "$APP_DIR/pom.xml" >/dev/null 2>&1; then
  STAT_CMD=(stat -c '%Y %n')
fi

snapshot() {
  find "$APP_DIR/src" "$APP_DIR/pom.xml" -type f \
    \( -name '*.java' -o -name '*.yml' -o -name '*.yaml' -o -name '*.xml' \
    -o -name '*.properties' -o -name '*.sql' \) \
    -exec "${STAT_CMD[@]}" {} + 2>/dev/null | sort | shasum | cut -d' ' -f1
}

APP_PID=""

stop_app() {
  if [[ -n "$APP_PID" ]] && kill -0 "$APP_PID" 2>/dev/null; then
    kill "$APP_PID" 2>/dev/null || true
    wait "$APP_PID" 2>/dev/null || true
  fi
  APP_PID=""
  # mvn spring-boot:run forks a JVM; killing the build process does not always
  # take it down, so make sure the port is actually free before the next start.
  free_ports
}

start_app() {
  free_ports
  print_restart_stamp
  "$APP_DIR/scripts/with-https.sh" "$APP_DIR/scripts/with-ssdnodes-test.sh" "${CMD[@]}" &
  APP_PID=$!
}

trap 'stop_app; echo "[watch] stopped"; exit 130' INT TERM

echo "[watch] starting (debounce ${DEBOUNCE}s)"
start_app
if [[ "$OPEN_TESTER" -eq 1 ]]; then
  open_tester_when_ready &
fi
last="$(snapshot)"

while true; do
  sleep "$DEBOUNCE"
  current="$(snapshot)"
  [[ "$current" == "$last" ]] && continue

  # Something changed: keep waiting until a full debounce window stays quiet, so
  # saving several files in a row (or a formatter touching many) is one restart.
  while [[ "$current" != "$last" ]]; do
    last="$current"
    sleep "$DEBOUNCE"
    current="$(snapshot)"
  done
  last="$current"

  echo "[watch] change detected — restarting"
  stop_app
  start_app
done
