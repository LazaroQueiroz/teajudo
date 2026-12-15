"""Erros em application/problem+json (RFC 9457) e validação de entrada."""

from http import HTTPStatus
from typing import Annotated

from fastapi import FastAPI, HTTPException
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import AfterValidator, StringConstraints
from starlette.exceptions import HTTPException as StarletteHTTPException

NOT_FOUND = "Não encontrado."

FIELDS = {
    "name": "nome",
    "occupation": "ocupação",
    "email": "e-mail",
    "password": "senha",
    "title": "título",
    "body": "texto",
    "text": "texto",
    "reason": "motivo",
    "specialty": "especialidade",
    "council": "conselho",
    "registry": "registro",
    "adult": "confirmação de maioridade",
}


def problem(status: int, detail: str, headers: dict | None = None) -> JSONResponse:
    return JSONResponse(
        {"title": HTTPStatus(status).phrase, "status": status, "detail": detail},
        status,
        headers,
        media_type="application/problem+json",
    )


def fail(status: int, detail: str, headers: dict | None = None):
    raise HTTPException(status, detail, headers)


def parse_id(value: str) -> int:
    """Ids são opacos para o cliente; qualquer coisa fora do formato simplesmente não existe."""
    if value.isascii() and value.isdigit() and len(value) < 19:
        return int(value)
    fail(404, NOT_FOUND)


def clean(value: str) -> str:
    """O PostgreSQL não aceita NUL nem surrogates soltos; recusa na borda."""
    if "\x00" in value:
        raise ValueError("caractere inválido")
    value.encode()
    return value


def Text(min_length: int, max_length: int, strip: bool = True):
    limits = StringConstraints(strip_whitespace=strip, min_length=min_length, max_length=max_length)
    return Annotated[str, limits, AfterValidator(clean)]


def install(app: FastAPI) -> None:
    @app.exception_handler(StarletteHTTPException)
    def http_error(_, exc: StarletteHTTPException):
        detail = exc.detail
        if detail == HTTPStatus(exc.status_code).phrase:  # erros gerados pelo próprio framework
            detail = {404: NOT_FOUND, 405: "Método não permitido."}.get(exc.status_code, "Requisição inválida.")
        return problem(exc.status_code, detail, exc.headers)

    @app.exception_handler(RequestValidationError)
    def invalid(_, exc: RequestValidationError):
        field = exc.errors()[0]["loc"][-1]
        detail = f"Verifique o campo {FIELDS.get(field, field)}." if isinstance(field, str) else "Requisição inválida."
        return problem(422, detail)
