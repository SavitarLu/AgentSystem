#!/usr/bin/env bash

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="$SCRIPT_DIR/.env.remote-db.local"

if [[ ! -f "$ENV_FILE" ]]; then
  echo "Missing env file: $ENV_FILE" >&2
  exit 1
fi

if ! command -v mvn >/dev/null 2>&1; then
  echo "Missing Maven executable: mvn" >&2
  exit 1
fi

set -a
. "$ENV_FILE"
set +a

exec mvn spring-boot:run
