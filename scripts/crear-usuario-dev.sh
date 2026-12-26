#!/bin/sh
# Crea un usuario ya confirmado en la base local de docker compose.
set -eu
cd "$(dirname "$0")/.."

if [ -f .env ]; then
    set -a
    . ./.env
    set +a
fi

: "${DEV_USER_EMAIL:?define DEV_USER_EMAIL en .env}"
: "${DEV_USER_PASSWORD:?define DEV_USER_PASSWORD en .env}"
PSQL="${PSQL:-docker compose exec -T db psql -U ${DB_USERNAME:-postgres} -d parqueaderos}"

$PSQL -q \
    -v correo="$DEV_USER_EMAIL" \
    -v password="$DEV_USER_PASSWORD" \
    -v rol="${DEV_USER_ROLE:-SUPER_ADMIN}" \
    < scripts/usuario-dev.sql
