# Showcase FastAPI Products API

This API-only FastAPI service implements the same read-only product catalogue contract as the Spring Boot, Quarkus, Micronaut, and Django backends. It owns the PostgreSQL `fast` schema and seeds the same 20 products.

## API

```http
GET /api/products
```

Products are returned in ID order with `id`, `title`, `price`, `description`, `category`, `image`, and a nested `rating` object. The endpoint does not accept writes.

## Local development

Requires Python 3.15 and [uv](https://docs.astral.sh/uv/).

```bash
uv sync
uv run alembic upgrade head
uv run uvicorn fast.main:app --reload
```

By default, the service uses a local SQLite database. To use PostgreSQL, set `DATABASE_URL` before migrating and starting the service:

```bash
export DATABASE_URL=postgresql+psycopg://showcase:change-me@localhost:5432/showcase
uv run alembic upgrade head
uv run uvicorn fast.main:app --reload
```

The PostgreSQL migration creates the `fast` schema, tables, and seeded catalogue.

## Docker

The service is included in the repository Compose stack:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build fast
```

Compose exposes the API at <http://localhost:8084/api/products>. Set `FAST_PORT` to change the host port. The container applies Alembic migrations at startup and serves the API with Uvicorn.

## Tests

The integration tests use FastAPI's test client and an isolated SQLite database:

```bash
uv run --group dev python -m unittest discover -s tests -v
```