# Showcase Django API

A Django service that exposes the Showcase product catalogue over a read-only REST API. Product and category data is stored in PostgreSQL when `DATABASE_URL` is configured; local development can use SQLite.

## Table of Contents

- [Architecture](#architecture)
- [API](#api)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)
- [Running Locally](#running-locally)
- [Running Tests](#running-tests)
- [Building](#building)
- [Docker Compose](#docker-compose)
- [Kubernetes deployment](#kubernetes-deployment)
- [Configuration](#configuration)

## Architecture

```text
Angular client
    │ GET /api/products
    ▼
Django REST view
    │
    ▼
Product and category models
    │
    ├── PostgreSQL (django schema)
    └── SQLite (local development default)
```

Django migrations create the product tables and seed the catalogue. With PostgreSQL, the app uses the `django` schema. The catalogue contains 20 seeded products across four categories. The API stores image paths, not host-specific URLs. Angular combines each path with its configured Garage image base URL; Garage serves the image files separately.

## API

| Method | Path            | Description                                   |
| ------ | --------------- | --------------------------------------------- |
| `GET`  | `/api/products` | Returns all products ordered by ascending ID. |

Example:

```bash
curl http://localhost:8000/api/products
```

Example response:

```json
[
  {
    "id": 1,
    "title": "Fjallraven - Foldsack No. 1 Backpack, Fits 15 Laptops",
    "price": 109.95,
    "description": "Your perfect pack for everyday use and walks in the forest. Stash your laptop (up to 15 inches) in the padded sleeve, your everyday",
    "category": "men's clothing",
    "image": "81fPKd-2AYL._AC_SL1500_t.png",
    "rating": {
      "rate": 3.9,
      "count": 120
    }
  }
]
```

Each product response contains:

| Field         | Type   | Description                            |
| ------------- | ------ | -------------------------------------- |
| `id`          | number | Product identifier                     |
| `title`       | string | Product title                          |
| `price`       | number | Product price                          |
| `description` | string | Product description                    |
| `category`    | string | Category name                          |
| `image`       | string | Relative path to the product image        |
| `rating`      | object | Rating with numeric `rate` and `count` |

The API currently provides this read-only endpoint; it does not expose product mutation or cart endpoints. The API returns an image path; the Angular app resolves it against its configured Garage image base URL.

The root path `/` redirects to Swagger UI at `/docs/`; OpenAPI JSON is at `/openapi.json`.
The document is maintained in [openapi.yaml](openapi.yaml) and bundled in the production image.
CI compares it with the [shared contract](../api-contract/openapi.yaml), and tests validate
actual catalogue responses against it. The Docker build context is the `backend` directory.

## Project Structure

```text
config/
├── settings.py
├── urls.py
└── wsgi.py
src/products/
├── migrations/
├── models.py
├── tests.py
└── views.py
manage.py
pyproject.toml
uv.lock
Dockerfile
```

## Tech Stack

| Layer             | Technology                       |
| ----------------- | -------------------------------- |
| Framework         | Django                           |
| Language          | Python 3.15                      |
| Dependency manager| uv                               |
| Persistence       | Django ORM                       |
| Database          | PostgreSQL, SQLite for local use |
| Schema management | Django migrations                |
| Tests             | Django test framework            |
| Container runtime | Python slim image                |

## Running Locally

**Prerequisites:** Python 3.15 and uv. When `DATABASE_URL` is unset, local development uses `db.sqlite3` and does not require PostgreSQL.

From the Django project directory:

```bash
cd backend/jango
uv sync
uv run python manage.py migrate
uv run python manage.py runserver
```

The service listens on `http://localhost:8000`. To use PostgreSQL instead, set `DATABASE_URL` before running migrations; the database must exist and the user must have permission to create objects in the `django` schema. The API returns relative image paths and does not connect to Garage. To display product images in Angular, start Garage and its image importer; see the [Showcase README](../../README.md).

## Running Tests

```bash
uv sync --group dev
uv run --group dev python manage.py test products
```

With `DATABASE_URL` unset, Django creates its test database using in-memory SQLite, so PostgreSQL is not required. If `DATABASE_URL` is set, tests use a PostgreSQL test database instead.

## Building

Build the Python distribution:

```bash
uv build
```

The source distribution and wheel are written to `dist/`.

## Docker Compose

The API is part of the Showcase Compose stack. From the Showcase repository root, build and start Django and its PostgreSQL dependency:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build django
```

The API is available at `http://localhost:8083`. To start the full Showcase stack, including the Angular client and Garage image service, omit the service name:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build
```

Inside Compose, Django connects to PostgreSQL using the `postgres` service name. The Angular service reaches the API at `http://django:8000`.

## Kubernetes deployment

On the default branch, the backend pipeline deploys changed apps to `staging-showcase`. After this app passes staging, `production_django` is a manual promotion of the same image to `showcase`; it also waits for the manual `production_registry_secret` job. Django runs as the internal `ClusterIP` Service `django` on port `8000`, with no Ingress. PostgreSQL is available as `postgres:5432`, and its credentials come from the infrastructure-managed `showcase-postgres` Secret. The API does not require Garage; Angular uses Garage to serve product images. See the [Backend README](../README.md) and [Infrastructure README](../../infrastructure/README.md) for shared deployment prerequisites.

## Configuration

The service supports the following environment variables:

| Variable              | Default      | Purpose                                  |
| --------------------- | ------------ | ---------------------------------------- |
| `DATABASE_URL`         | SQLite (`db.sqlite3`) | Database connection URL                |
| `DJANGO_SECRET_KEY`    | Local development key | Django secret key                      |
| `DJANGO_DEBUG`         | `true` locally         | Enables Django debug mode               |
| `DJANGO_ALLOWED_HOSTS` | `localhost,127.0.0.1,testserver` | Comma-separated allowed host names |
| `DJANGO_PORT`          | `8083`                 | Host port published by Compose          |

The Django server listens on port `8000`; `DJANGO_PORT` configures only the host port published by Compose. The Compose configuration sets `DJANGO_DEBUG=false` and `DJANGO_ALLOWED_HOSTS=localhost,127.0.0.1`. When using PostgreSQL, the app creates and uses the `django` schema. The Compose stack's default database password is `change-me`; it is only a local-development placeholder. The API has no authentication; do not expose it or reuse the sample credentials in a shared or production environment.
