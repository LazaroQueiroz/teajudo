FROM python:3.13.18-slim-bookworm
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir --require-hashes --only-binary=:all: -r requirements.txt
COPY teajudo ./teajudo
RUN python -m compileall -q teajudo
USER 10001:10001
# --forwarded-allow-ips=*: a porta só é alcançável por localhost e pela rede do Compose (Caddy).
CMD ["uvicorn", "teajudo.main:app", "--host", "0.0.0.0", "--port", "8000", "--no-access-log", "--no-server-header", "--proxy-headers", "--forwarded-allow-ips=*"]
