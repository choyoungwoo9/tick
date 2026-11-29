#!/bin/sh
set -eu

REPOSITORY_ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)"
COMPOSE_FILE="$REPOSITORY_ROOT/compose.e2e.yaml"

docker compose -p tick-e2e -f "$COMPOSE_FILE" down --volumes --remove-orphans
docker compose -p tick-e2e -f "$COMPOSE_FILE" up -d --wait

cd "$REPOSITORY_ROOT/backend"
exec ./gradlew bootRun
