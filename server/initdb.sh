#!/bin/sh
# Roda uma única vez, na criação do volume, como superusuário. Depois disso ele não é mais usado.
set -eu
: "${DB_OWNER_PASSWORD:?}" "${DB_APP_PASSWORD:?}"
psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" \
    -v owner_pw="$DB_OWNER_PASSWORD" -v app_pw="$DB_APP_PASSWORD" <<'SQL'
CREATE ROLE teajudo_owner LOGIN PASSWORD :'owner_pw';
CREATE ROLE teajudo_app LOGIN PASSWORD :'app_pw';
ALTER DATABASE teajudo OWNER TO teajudo_owner;
SQL
