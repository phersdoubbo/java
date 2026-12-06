#!/usr/bin/env bash
# Guard for the plain-HTTP launch configurations in .vscode/launch.json.
#
# They run as a preLaunchTask: when tester.json targets https:// the app would come
# up on http://localhost:8081 and every test in the suite would fail in the browser
# as a network error, which looks like an API bug. Stop the launch here instead.
#
# The HTTPS configuration does not use this task, because it serves TLS.
set -euo pipefail

APP_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SUITE="$APP_DIR/tester.json"

if [[ ! -f "$SUITE" ]]; then
  exit 0
fi

TARGET="$(python3 -c 'import json,sys; print(json.load(open(sys.argv[1])).get("target", ""))' "$SUITE" 2>/dev/null || true)"

if [[ "$TARGET" == https://* ]]; then
  cat >&2 <<EOF

This launch configuration starts the Task Board on plain HTTP, but $SUITE
targets $TARGET.

Choose "TaskBoard (test tenant, HTTPS :8081)" from the Run menu instead, or set
tester.json's target back to http://localhost:8081 and re-upload the suite.

EOF
  exit 1
fi

exit 0
