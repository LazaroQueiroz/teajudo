#!/bin/sh
# Teste de ponta a ponta contra a API no ar: ./smoke.sh [url]. Grava um comentário.
set -eu
url=${1:-http://localhost:8001}
tem() { curl -fsS "$url$1" | grep -q "$2" || { echo "FALHOU: $1 não contém $2"; exit 1; }; }
status() { s=$(curl -s -o /dev/null -w '%{http_code}' -H 'Content-Type: application/json' -d "$2" "$url$1"); [ "$s" = "$3" ] || { echo "FALHOU: POST $1 devolveu $s, esperado $3"; exit 1; }; }

tem /health '"ok"'
tem '/posts?q=diagnostico' 'Diagnóstico'
tem /posts/3 'comentarios'
tem '/locais?tipo=CLINICA' 'UNINASSAU'
status /posts/1/comentarios '{"autor":"Teste","texto":"Ola"}' 201
status /posts/999/comentarios '{"autor":"Teste","texto":"Ola"}' 404
status /posts/1/comentarios '{"autor":"Teste","texto":"   "}' 422
echo OK
