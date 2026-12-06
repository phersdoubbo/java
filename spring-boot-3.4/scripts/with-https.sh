#!/usr/bin/env bash
# Serve the Task Board API over TLS so the browser suite runner at
# https://vazquezulloa.com/tester can call it as https://localhost:8080.
#
#   ./scripts/with-https.sh mvn spring-boot:run
#   ./scripts/with-https.sh ./scripts/with-ssdnodes-test.sh mvn spring-boot:run
#
# Certificates come from mkcert, whose local CA the browser trusts, and land in
# ./.certs (git-ignored). A self-signed cert would not do: fetch() from the
# tester page gets no interstitial to click through, it just fails.
#
# The CA lives beside the certs (CAROOT) so the trust step and the leaf always
# match, and so nothing is written outside the project.
set -euo pipefail

APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
CERT_DIR="$APP_DIR/.certs"
CERT="$CERT_DIR/localhost.pem"
KEY="$CERT_DIR/localhost-key.pem"
export CAROOT="$CERT_DIR/ca"

# mkcert shells out to keytool to reach the Java trust store, and a symlinked
# JAVA_HOME (e.g. /opt/homebrew/opt/openjdk) makes that call fail. Resolve it.
REAL_JAVA_HOME="$(java -XshowSettings:properties -version 2>&1 | awk -F' = ' '/java.home = /{print $2; exit}')"
if [[ -n "$REAL_JAVA_HOME" ]]; then
  export JAVA_HOME="$REAL_JAVA_HOME"
fi

if ! command -v mkcert >/dev/null 2>&1; then
  echo "mkcert is required: brew install mkcert" >&2
  exit 1
fi

mkdir -p "$CERT_DIR"

if [[ ! -f "$CERT" || ! -f "$KEY" ]]; then
  mkcert -cert-file "$CERT" -key-file "$KEY" localhost 127.0.0.1 ::1
fi

# Without a trusted CA the browser refuses the handshake. Installing it asks for
# your password once; the marker keeps later runs quiet.
if [[ ! -f "$CERT_DIR/.ca-trusted" ]]; then
  if mkcert -install; then
    touch "$CERT_DIR/.ca-trusted"
  else
    echo "warning: local CA not trusted — the browser will reject https://localhost" >&2
    echo "         run: CAROOT=\"$CAROOT\" mkcert -install" >&2
  fi
fi

export TASKBOARD_SSL_ENABLED=true
export TASKBOARD_SSL_CERTIFICATE="file:$CERT"
export TASKBOARD_SSL_KEY="file:$KEY"

if [[ $# -eq 0 ]]; then
  echo "cert=$CERT"
  echo "TASKBOARD_SSL_ENABLED=$TASKBOARD_SSL_ENABLED"
  echo "usage: ./scripts/with-https.sh mvn spring-boot:run"
  exit 0
fi

exec "$@"
