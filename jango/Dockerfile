FROM python:3.15-slim AS build

WORKDIR /app

RUN python -m pip install --no-cache-dir uv
COPY jango/pyproject.toml jango/uv.lock ./
RUN uv sync --frozen --no-dev --no-install-project --compile-bytecode
COPY jango/config ./config
COPY jango/src ./src
COPY jango/manage.py ./
RUN PYTHONPATH=/app/src /app/.venv/bin/python manage.py collectstatic --noinput

FROM python:3.15-slim

ENV PATH="/app/.venv/bin:$PATH" \
    PYTHONPATH="/app/src" \
    PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    DJANGO_DEBUG=false \
    DJANGO_ALLOWED_HOSTS=localhost,127.0.0.1

WORKDIR /app
COPY --from=build /app/.venv .venv
COPY jango/config ./config
COPY jango/src ./src
COPY jango/manage.py ./
COPY jango/openapi.yaml ./openapi.yaml
COPY --from=build /app/staticfiles ./staticfiles

RUN groupadd --system django \
    && useradd --system --gid django --home-dir /app django \
    && chown -R django:django /app

USER django

EXPOSE 8000

CMD ["sh", "-c", "python manage.py migrate --noinput && exec gunicorn config.wsgi:application --bind 0.0.0.0:8000 --workers 2"]
