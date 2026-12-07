FROM python:3.15-slim AS build

WORKDIR /app

RUN python -m pip install --no-cache-dir uv
COPY pyproject.toml uv.lock ./
RUN uv sync --frozen --no-dev --no-install-project --compile-bytecode

FROM python:3.15-slim

ENV PATH="/app/.venv/bin:$PATH" \
    PYTHONPATH="/app/src" \
    PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

WORKDIR /app
COPY --from=build /app/.venv .venv
COPY alembic.ini ./
COPY alembic ./alembic
COPY src ./src

RUN groupadd --system fast \
    && useradd --system --gid fast --home-dir /app fast \
    && chown -R fast:fast /app

USER fast

EXPOSE 8000

CMD ["sh", "-c", "alembic upgrade head && exec uvicorn fast.main:app --host 0.0.0.0 --port 8000"]
