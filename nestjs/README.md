# Showcase NestJS API

A NestJS service that exposes the Showcase product catalogue over a read-only REST API. Product and category data is stored in PostgreSQL, and a TypeORM migration creates and seeds the database schema on startup.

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
NestJS products controller
    │
    ▼
Products service → TypeORM repositories
    │
    ▼
PostgreSQL (nestjs schema)
```

The migration creates the `nestjs` schema, product and category tables, and seeds the catalogue. It contains 20 products across four categories. The API stores image paths, not host-specific URLs. Angular combines each path with its configured Garage image base URL; Garage serves the image files separately.

## API

| Method | Path            | Description                                   |
| ------ | --------------- | --------------------------------------------- |
| `GET`  | `/api/products` | Returns all products ordered by ascending ID. |

Example:

```bash
curl http://localhost:3000/api/products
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

The API is read-only and does not expose product mutation or cart endpoints. The API returns an image path; the Angular app resolves it against its configured Garage image base URL.

The root path `/` redirects to Swagger UI at `/docs`; OpenAPI JSON is at `/openapi.json`. CI compares the
generated catalogue document against the [shared contract](../api-contract/openapi.yaml).

## Project Structure

```text
src/
├── database/
│   ├── database-options.ts
│   └── migrations/initial-products.ts
├── products/
│   ├── entities/
│   │   ├── category.entity.ts
│   │   └── product.entity.ts
│   ├── catalogue.ts
│   ├── product.ts
│   ├── products.controller.ts
│   ├── products.module.ts
│   └── products.service.ts
├── app.module.ts
├── documentation.controller.ts
├── main.ts
└── openapi.ts
test/
├── app.e2e-spec.ts
└── setup.ts
Dockerfile
package.json
package-lock.json
```

## Tech Stack

| Layer             | Technology                       |
| ----------------- | -------------------------------- |
| Framework         | NestJS 12                        |
| Language          | TypeScript                       |
| Runtime           | Node.js 24                       |
| Persistence       | TypeORM                          |
| Database          | PostgreSQL                      |
| Schema management | TypeORM migrations               |
| Tests             | Vitest, Supertest, SQL.js        |
| Container runtime | Node.js 24 Alpine                |

## Running Locally

**Prerequisites:** Node.js 24, npm, and PostgreSQL. The default local connection expects a database named `showcase`, user `showcase`, and password `change-me`.

From the Showcase repository root, start the PostgreSQL service:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up -d postgres
```

Then start the API from the NestJS project directory:

```bash
cd backend/nestjs
npm ci
npm run start:dev
```

The API listens on `http://localhost:3000`. On startup, the TypeORM migration creates the `nestjs` schema and seeds the catalogue. The API returns relative image paths and does not connect to Garage. To display product images in Angular, start Garage and its image importer; see the [Showcase README](../../README.md).

## Running Tests

```bash
npm run test:e2e
```

The integration tests exercise the HTTP application with an in-memory SQL.js database and seeded test data. They do not require PostgreSQL or Docker.

## Building

Build the application:

```bash
npm run build
```

The compiled application is written to `dist/`.

## Docker Compose

The API is part of the Showcase Compose stack. From the Showcase repository root, build and start NestJS and its PostgreSQL dependency:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build nestjs
```

The API is available at `http://localhost:8086`. To start the full Showcase stack, including the Angular client and Garage image service, omit the service name:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build
```

Inside Compose, NestJS connects to PostgreSQL using the `postgres` service name. The Angular service reaches the API at `http://nestjs:3000`.

## Kubernetes deployment

On the default branch, the backend pipeline deploys changed apps to `staging-showcase`. After this app passes staging, `production_nestjs` is a manual promotion of the same image to `showcase`; it also waits for the manual `production_registry_secret` job. NestJS runs as the internal `ClusterIP` Service `nestjs` on port `3000`, with no Ingress. PostgreSQL is available as `postgres:5432`, and its credentials come from the infrastructure-managed `showcase-postgres` Secret. The API does not require Garage; Angular uses Garage to serve product images. See the [Backend README](../README.md) and [Infrastructure README](../../infrastructure/README.md) for shared deployment prerequisites.

## Configuration

The service supports these environment variables:

| Variable       | Default                                                  | Purpose                       |
| -------------- | -------------------------------------------------------- | ----------------------------- |
| `DATABASE_URL` | `postgresql://showcase:change-me@localhost:5432/showcase` | PostgreSQL connection URL      |
| `PORT`         | `3000`                                                   | HTTP port inside the service   |
| `NESTJS_PORT`  | `8086`                                                   | Host port published by Compose |

The API creates and uses the `nestjs` schema. The Compose stack's default database password is `change-me`; it is only a local-development placeholder. The API has no authentication; do not expose it or reuse the sample credentials in a shared or production environment.
