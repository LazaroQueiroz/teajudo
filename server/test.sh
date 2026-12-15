#!/bin/sh
# Sobe um Postgres descartável (projeto Compose próprio), migra do zero e roda o pytest.
set -eu
cd "$(dirname "$0")"
export POSTGRES_PASSWORD=teste_super DB_OWNER_PASSWORD=teste_owner DB_APP_PASSWORD=teste_app
dc() { docker compose -p "${TEST_PROJECT:-teajudo-test}" --env-file /dev/null -f compose.yaml -f compose.test.yaml "$@"; }
trap 'dc down -v --remove-orphans >/dev/null 2>&1' EXIT
dc up -d --wait db
dc run --rm migrate
addr=$(dc port db 5432)
TEST_DATABASE_URL="postgres://teajudo_app:$DB_APP_PASSWORD@$addr/teajudo" \
TEST_OWNER_DATABASE_URL="postgres://teajudo_owner:$DB_OWNER_PASSWORD@$addr/teajudo" \
    python -m pytest "$@"
