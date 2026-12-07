# Jango Products API

This project is an API-only Django implementation of the product catalogue endpoints in the Spring Boot, Quarkus, and Micronaut services.

## API

```http
GET /api/products
```

The endpoint returns products ordered by ID as JSON. Each item has the same response shape as the Java APIs:

```json
{
  "id": 1,
  "title": "Product title",
  "price": 12.5,
  "description": "Product description",
  "category": "electronics",
  "image": "https://example.test/product.png",
  "rating": {
    "rate": 4.5,
    "count": 7
  }
}
```

The endpoint is read-only. Product and category records are stored in the `products` and `categories` tables, isolated in PostgreSQL's `django` schema when using PostgreSQL. The initial migration creates that schema and seeds the same catalogue used by the Java backends.

## Local development

Requires Python 3.15 and [uv](https://docs.astral.sh/uv/).

```bash
uv sync
uv run python manage.py migrate
uv run python manage.py runserver
```

The API is available at <http://localhost:8000/api/products>. Without a database URL, the project uses its local SQLite database. To use PostgreSQL, set `DATABASE_URL` before migrating or starting the server:

```bash
DATABASE_URL=postgresql://showcase:change-me@localhost:5432/showcase \
  uv run python manage.py migrate
DATABASE_URL=postgresql://showcase:change-me@localhost:5432/showcase \
  uv run python manage.py runserver
```

The PostgreSQL connection uses the `django,public` search path. The migration creates the `django` schema if it does not exist. Override `DJANGO_SECRET_KEY`, `DJANGO_DEBUG`, and `DJANGO_ALLOWED_HOSTS` for non-local environments; the checked-in defaults are for local development only.

## Docker

Build and run the API with the Showcase PostgreSQL service from the repository root:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build django
```

Compose exposes the API at <http://localhost:8083/api/products>. Set `DJANGO_PORT` to change the host port. The container runs database migrations at startup and serves the API with Gunicorn.

## Tests

The integration tests use Django's test client and an isolated SQLite test database:

```bash
uv run python manage.py test products
```