#!/usr/bin/env bash

set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BACKEND_DIR="$ROOT_DIR/backend"
FRONTEND_DIR="$ROOT_DIR/frontend"
BACKEND_SCRIPT="$BACKEND_DIR/run-with-server-db.sh"

BACKEND_PID=""
FRONTEND_PID=""

cleanup() {
  local exit_code=$?

  if [[ -n "${BACKEND_PID}" ]] && kill -0 "${BACKEND_PID}" >/dev/null 2>&1; then
    kill "${BACKEND_PID}" >/dev/null 2>&1 || true
  fi

  if [[ -n "${FRONTEND_PID}" ]] && kill -0 "${FRONTEND_PID}" >/dev/null 2>&1; then
    kill "${FRONTEND_PID}" >/dev/null 2>&1 || true
  fi

  wait "${BACKEND_PID:-}" >/dev/null 2>&1 || true
  wait "${FRONTEND_PID:-}" >/dev/null 2>&1 || true

  exit "$exit_code"
}

trap cleanup EXIT INT TERM

if [[ ! -x "$BACKEND_SCRIPT" ]]; then
  echo "Missing backend launcher: $BACKEND_SCRIPT" >&2
  echo "Run: chmod +x $BACKEND_SCRIPT" >&2
  exit 1
fi

if ! command -v npm >/dev/null 2>&1; then
  echo "Missing npm executable." >&2
  exit 1
fi

if [[ ! -d "$FRONTEND_DIR/node_modules" ]]; then
  echo "Missing frontend dependencies. Run: cd $FRONTEND_DIR && npm install" >&2
  exit 1
fi

echo "Starting AgentSystem..."
echo "Backend:  $BACKEND_SCRIPT"
echo "Frontend: npm run dev"
echo "URLs:"
echo "  Frontend: http://localhost:5173"
echo "  Backend:  http://localhost:8080"
echo

(
  cd "$BACKEND_DIR"
  exec "$BACKEND_SCRIPT"
) &
BACKEND_PID=$!

(
  cd "$FRONTEND_DIR"
  exec npm run dev
) &
FRONTEND_PID=$!

echo "Backend PID:  $BACKEND_PID"
echo "Frontend PID: $FRONTEND_PID"
echo "Press Ctrl+C to stop both services."
echo

while true; do
  if ! kill -0 "$BACKEND_PID" >/dev/null 2>&1; then
    wait "$BACKEND_PID"
    echo "Backend process exited." >&2
    exit 1
  fi

  if ! kill -0 "$FRONTEND_PID" >/dev/null 2>&1; then
    wait "$FRONTEND_PID"
    echo "Frontend process exited." >&2
    exit 1
  fi

  sleep 2
done
