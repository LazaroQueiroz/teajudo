import hashlib
import json
import logging
import sys
import time
import traceback
from contextlib import asynccontextmanager

from fastapi import FastAPI
from starlette.datastructures import Headers, MutableHeaders
from starlette.middleware.gzip import GZipMiddleware

from . import auth, chat, config, errors, feed, me, moderation, places, professionals
from .db import DB, pool

log = logging.getLogger("teajudo")
log.addHandler(logging.StreamHandler(sys.stdout))
log.setLevel(logging.INFO)
log.propagate = False


class Gate:
    """Limite de corpo, ETag, cabeçalhos e log de acesso (sem query string, corpo ou mensagem de exceção)."""

    def __init__(self, app):
        self.app = app

    async def __call__(self, scope, receive, send):
        if scope["type"] != "http":
            return await self.app(scope, receive, send)
        started = time.perf_counter()
        status, extra = 500, {}
        try:
            status = await self._handle(scope, receive, send)
        except Exception as exc:
            # A mensagem da exceção pode conter dados do usuário: registra só o tipo e a pilha.
            extra = {"error": type(exc).__name__, "trace": "".join(traceback.format_tb(exc.__traceback__))}
            await errors.problem(500, "Algo deu errado. Tente de novo.")(scope, receive, send)
        entry = {"method": scope["method"], "path": scope["path"], "status": status}
        entry["ms"] = round((time.perf_counter() - started) * 1000, 1)
        log.info(json.dumps(entry | extra))

    async def _handle(self, scope, receive, send) -> int:
        body, more = b"", True
        while more:
            message = await receive()
            if message["type"] == "http.disconnect":
                return 499
            body += message.get("body", b"")
            more = message.get("more_body", False)
            if len(body) > config.MAX_BODY:
                await errors.problem(413, "Envio grande demais.")(scope, receive, send)
                return 413

        replayed = False

        async def replay():
            nonlocal replayed
            if replayed:
                return await receive()
            replayed = True
            return {"type": "http.request", "body": body, "more_body": False}

        start, chunks = {}, []

        async def capture(message):
            if message["type"] == "http.response.start":
                start.update(message)
            else:
                chunks.append(message.get("body", b""))

        await self.app(scope, replay, capture)
        content = b"".join(chunks)
        headers = MutableHeaders(raw=list(start["headers"]))
        status = start["status"]
        headers["X-Content-Type-Options"] = "nosniff"
        headers["Cache-Control"] = "no-store"
        if scope["method"] == "GET" and status == 200:
            etag = f'W/"{hashlib.sha256(content).hexdigest()[:32]}"'
            headers["ETag"] = etag
            headers["Cache-Control"] = "private, no-cache"
            headers.add_vary_header("Authorization")
            if Headers(scope=scope).get("if-none-match") == etag:
                status, content = 304, b""
                del headers["content-length"]
        await send({"type": "http.response.start", "status": status, "headers": headers.raw})
        await send({"type": "http.response.body", "body": content})
        return status


@asynccontextmanager
async def lifespan(_):
    pool.open()
    yield
    pool.close()


def create_app() -> FastAPI:
    app = FastAPI(
        title="TEAjudo API",
        version="1",
        lifespan=lifespan,
        docs_url=None if config.PRODUCTION else "/docs",
        redoc_url=None,
        openapi_url=None if config.PRODUCTION else "/openapi.json",
    )
    errors.install(app)
    app.add_middleware(Gate)
    app.add_middleware(GZipMiddleware, minimum_size=1000)
    for module in (auth, me, feed, chat, places, professionals, moderation):
        app.include_router(module.router, prefix="/v1")

    @app.get("/health")
    def health(conn: DB):
        conn.execute("SELECT 1")
        return {"status": "ok"}

    return app


app = create_app()
