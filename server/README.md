# TEAjudo API

API em FastAPI com PostgreSQL, em dois contêineres. É um protótipo: **o app Android ainda não a consome** e
não há autenticação, por isso a porta só escuta em `localhost`.

| Método | Rota | O que faz |
| --- | --- | --- |
| GET | `/health` | API e banco no ar |
| GET | `/posts?q=` | lista e busca publicações |
| GET | `/posts/{id}` | publicação com comentários |
| POST | `/posts/{id}/comentarios` | comenta (`autor`, `texto`) |
| GET | `/locais?tipo=&q=` | rede de apoio |

Documentação navegável em `/docs`.

```sh
cp .env.example .env          # troque a senha
docker compose up -d --build
./smoke.sh                    # teste de ponta a ponta
```

Em um servidor remoto, abra um túnel e acesse `http://localhost:8001/docs`:

```sh
ssh -L 8001:localhost:8001 SEU_SERVIDOR
```
