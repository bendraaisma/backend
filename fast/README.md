# Showcase FastAPI API

A FastAPI service that exposes the Showcase product catalogue over a read-only REST API. Product and category data is stored in PostgreSQL when `DATABASE_URL` is configured; local development defaults to SQLite.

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
FastAPI route
    │
    ▼
SQLAlchemy models and session
    │
    ├── PostgreSQL (fastapi schema)
    └── SQLite (local development default)
```

Alembic applies the database migration and seeds the catalogue. With PostgreSQL, the app uses the `fastapi` schema. The catalogue contains 20 seeded products across four categories. The API stores image paths, not host-specific URLs. Angular combines each path with its configured Garage image base URL; Garage serves the image files separately.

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

The API currently provides this read-only endpoint; it does not expose product mutation or cart endpoints. When accessed directly, the root path `/` redirects to interactive API documentation at `/docs`, and OpenAPI JSON is available at `/openapi.json`. The shared catalogue contract and compatibility checks are described in the [backend README](../README.md#shared-api-contract). The API returns an image path; the Angular app resolves it against its configured Garage image base URL.

## Project Structure

```text
alembic/
├── env.py
└── versions/0001_products.py
src/fast/
├── catalogue.py
├── database.py
├── main.py
├── models.py
└── schemas.py
tests/
└── test_products_api.py
pyproject.toml
uv.lock
Dockerfile
```

## Tech Stack

| Layer             | Technology                        |
| ----------------- | --------------------------------- |
| Framework         | FastAPI                           |
| Language          | Python 3.15                       |
| Dependency manager| uv                                |
| Persistence       | SQLAlchemy                        |
| Database          | PostgreSQL, SQLite for local use  |
| Schema management | Alembic                           |
| Tests             | unittest, temporary SQLite database |
| Container runtime | Python slim image                 |

## Running Locally

**Prerequisites:** Python 3.15 and uv. When `DATABASE_URL` is unset, local development uses the SQLite database `fastapi.db` and does not require PostgreSQL.

From the FastAPI project directory:

```bash
cd backend/fast
uv sync
uv run alembic upgrade head
uv run uvicorn fast.main:app --reload
```

The service listens on `http://localhost:8000`. Alternatively, `uv run fast` starts the packaged entry point on loopback; set `PORT` to change its port. The container uses its own Uvicorn command and listens on all container interfaces so other services can reach it. To use PostgreSQL instead, set `DATABASE_URL` before applying migrations; the database must exist and the user must have permission to create objects in the `fastapi` schema. The API returns relative image paths and does not connect to Garage. To display product images in Angular, start Garage and its image importer; see the [Showcase README](../../README.md).

## Running Tests

```bash
uv run --group dev python -m unittest discover -s tests -v
```

Tests create an isolated temporary SQLite database and do not require PostgreSQL or Docker.

## Building

Build the Python distribution:

```bash
uv build
```

The source distribution and wheel are written to `dist/`.

## Docker Compose

The API is part of the Showcase Compose stack. From the Showcase repository root, build and start FastAPI and its PostgreSQL dependency:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build fast
```

The API is available at `http://localhost:8084`. To start the full Showcase stack, including the Angular client and Garage image service, omit the service name:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build
```

Inside Compose, FastAPI connects to PostgreSQL using the `postgres` service name. The Angular service reaches the API at `http://fast:8000`.

## Kubernetes deployment

On the default branch, the backend pipeline deploys changed apps to `staging-showcase`. After this app passes staging, `production_fast` is a manual promotion of the same image to `showcase`; it also waits for the manual `production_registry_secret` job. FastAPI runs as the internal `ClusterIP` Service `fast` on port `8000`, with no Ingress. PostgreSQL is available as `postgres:5432`, and its credentials come from the infrastructure-managed `showcase-postgres` Secret. The API does not require Garage; Angular uses Garage to serve product images. See the [Backend README](../README.md) and [Infrastructure README](../../infrastructure/README.md) for shared deployment prerequisites.

## Configuration

The service supports the following environment variables:

| Variable       | Default                | Purpose                        |
| -------------- | ---------------------- | ------------------------------ |
| `DATABASE_URL` | `sqlite:///./fastapi.db` | Database connection URL       |
| `FAST_PORT`    | `8084`                 | Host port published by Compose  |

The FastAPI server listens on port `8000`; `FAST_PORT` configures only the host port published by Compose. When using PostgreSQL, the app creates and uses the `fastapi` schema. The Compose stack's default database password is `change-me`; it is only a local-development placeholder. The API has no authentication; do not expose it or reuse the sample credentials in a shared or production environment.
