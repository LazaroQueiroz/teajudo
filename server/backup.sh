#!/usr/bin/env bash
# Backup cifrado com age: AGE_RECIPIENT=age1... ./backup.sh [pasta]
# A chave privada (age-keygen) fica FORA do servidor.
set -euo pipefail
umask 077
cd "$(dirname "$0")"
: "${AGE_RECIPIENT:?defina a chave pública age}"
dir=${1:-backups}
mkdir -p "$dir"
file="$dir/teajudo-$(date -u +%Y%m%dT%H%M%SZ).dump.age"
trap 'rm -f "$file.tmp"' EXIT
docker compose exec -T db pg_dump -U postgres -Fc teajudo | age -r "$AGE_RECIPIENT" >"$file.tmp"
mv "$file.tmp" "$file"
echo "$file"
