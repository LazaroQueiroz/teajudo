"""API do TEAjudo: publicações, comentários e rede de apoio.

Protótipo: o app Android ainda não consome esta API, e não há autenticação.
"""
from typing import Annotated, Literal

import psycopg
from fastapi import FastAPI, HTTPException, Query
from psycopg.rows import dict_row
from pydantic import BaseModel, StringConstraints

app = FastAPI(title="TEAjudo API", version="0.1.0")

# Contém o termo, sem diferenciar maiúsculas nem acentos. Termo vazio traz tudo.
BUSCA = "strpos(lower(unaccent({})), lower(unaccent(%(q)s))) > 0"


def consulta(sql, params=None):
    # shortcut: uma conexão por requisição; usar pool se houver carga real. Conexão vem das variáveis PG*.
    with psycopg.connect(row_factory=dict_row) as conn:
        return conn.execute(sql, params).fetchall()


class NovoComentario(BaseModel):
    autor: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=80)]
    texto: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=500)]


@app.get("/health")
def health():
    consulta("SELECT 1")
    return {"status": "ok"}


@app.get("/posts")
def listar_posts(q: Annotated[str, Query(max_length=100)] = ""):
    campos = "concat_ws(' ', titulo, texto, autor, funcao)"
    return consulta(f"SELECT * FROM posts WHERE {BUSCA.format(campos)} ORDER BY id", {"q": q.strip()})


@app.get("/posts/{post_id}")
def ver_post(post_id: int):
    posts = consulta("SELECT * FROM posts WHERE id = %s", [post_id])
    if not posts:
        raise HTTPException(404, "Publicação não encontrada")
    comentarios = consulta("SELECT autor, texto FROM comentarios WHERE post_id = %s ORDER BY id", [post_id])
    return {**posts[0], "comentarios": comentarios}


@app.post("/posts/{post_id}/comentarios", status_code=201)
def comentar(post_id: int, comentario: NovoComentario):
    try:
        return consulta(
            "INSERT INTO comentarios (post_id, autor, texto) VALUES (%s, %s, %s) RETURNING autor, texto",
            [post_id, comentario.autor, comentario.texto],
        )[0]
    except psycopg.errors.ForeignKeyViolation:
        raise HTTPException(404, "Publicação não encontrada")


@app.get("/locais")
def listar_locais(
    tipo: Literal["ONG", "CLINICA", "ESCOLA"] | None = None,
    q: Annotated[str, Query(max_length=100)] = "",
):
    campos = "concat_ws(' ', nome, descricao, endereco)"
    return consulta(
        f"SELECT * FROM locais WHERE (%(tipo)s::text IS NULL OR tipo = %(tipo)s) AND {BUSCA.format(campos)} ORDER BY id",
        {"tipo": tipo, "q": q.strip()},
    )
