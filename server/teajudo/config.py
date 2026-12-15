import os

DATABASE_URL = os.environ.get("DATABASE_URL", "")
# Sem APP_ENV assume produção: nada de /docs nem dados de demonstração por engano.
APP_ENV = os.environ.get("APP_ENV", "production")
PRODUCTION = APP_ENV == "production"

ACCESS_TTL = 15 * 60  # segundos
REFRESH_TTL_DAYS = 30
CONSENT_VERSION = "2026-12"
MAX_BODY = 64 * 1024
