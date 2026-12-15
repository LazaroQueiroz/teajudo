# TEAjudo API

FastAPI + psycopg 3 + PostgreSQL 17, sem ORM nem serviços auxiliares. Implementa
[`contract/openapi.yaml`](../contract/openapi.yaml), que é a fonte da verdade, mais `GET /health`.

## Subir

```sh
cp .env.example .env      # preencha as três senhas (openssl rand -hex 24)
docker compose up -d --build --wait db api     # migra e sobe a API em 127.0.0.1:8001
```

Com domínio e TLS automático (Caddy): preencha `DOMAIN` e rode `docker compose --profile tls up -d --build`.
Sem o perfil `tls` a API só escuta em `localhost` (use um túnel: `ssh -L 8001:localhost:8001 SEU_SERVIDOR`).

Desenvolvimento: `APP_ENV=development` no `.env` liga `/docs` e permite os dados fictícios
(`docker compose exec api python -m teajudo.admin seed-demo`, entra com `demo@teajudo.app` / `teajudo123`).

As senhas do `.env` só são aplicadas quando o volume `pgdata` é criado; para trocar depois, use `ALTER ROLE`.
O volume `dados` do protótipo anterior não é usado nem apagado.

## Moderação

```sh
docker compose exec api python -m teajudo.admin reports [--all]
docker compose exec api python -m teajudo.admin resolve 3 --note "removido"
docker compose exec api python -m teajudo.admin remove post|comment|message ID
docker compose exec api python -m teajudo.admin suspend|unsuspend|promote USUARIO   # id ou e-mail
docker compose exec api python -m teajudo.admin pending                              # aguardando verificação
docker compose exec api python -m teajudo.admin verify USUARIO                       # confira o conselho antes
```

## Segurança e dados

- Papéis no banco: `teajudo_owner` migra, `teajudo_app` só faz DML (e só inclui em `audit_log`); o superusuário
  só cria o volume e faz backup.
- Senhas em argon2id; tokens opacos guardados em hash (acesso 15 min, refresh 30 dias com rotação; reuso derruba
  a sessão). Limite de tentativas gravado no banco.
- Logs em JSON com método, caminho, status e duração. Sem query string, corpo ou mensagem de exceção.
- LGPD: consentimento registrado no cadastro, `GET /v1/me/export` e `DELETE /v1/me` (apaga em cascata,
  inclusive as conversas diretas da pessoa). Denúncias feitas por ela ficam, sem autor.

## Migrações

SQL puro em `migrations/` (dbmate), sempre para a frente. `docker compose run --rm migrate` aplica as pendentes.

## Backup e restauração

Instale o [age](https://github.com/FiloSottile/age). Gere a chave **em outra máquina** (`age-keygen -o chave.txt`)
e leve para o servidor só a chave pública. Agende no cron e copie os arquivos para fora do servidor.

```sh
AGE_RECIPIENT=age1... ./backup.sh            # grava backups/teajudo-<data>.dump.age
```

Restaurar (sobrescreve o banco atual):

```sh
docker compose stop api
age -d -i chave.txt backups/ARQUIVO.dump.age |
  docker compose exec -T db pg_restore -U postgres -d teajudo --clean --if-exists --exit-on-error --single-transaction
docker compose up -d --wait api
```

Em um servidor novo, rode antes `docker compose up -d --wait db` para criar os papéis. Um backup restaurado traz
de volta contas excluídas depois dele: apague-as de novo (estão em `audit_log` do banco antigo, se disponível).

## Testes

Precisa de Docker. Cria um Postgres descartável no projeto Compose `teajudo-test`, migra do zero e apaga tudo.

```sh
python -m venv .venv && . .venv/bin/activate && pip install -r requirements-dev.txt
ruff check . && ruff format --check . && ./test.sh
```

Dependências de produção: edite `requirements.in` e regenere com
`pip-compile --generate-hashes --strip-extras requirements.in` (Python 3.13).
