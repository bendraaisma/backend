# Showcase Quarkus API

A Quarkus service that exposes the Showcase product catalogue over a read-only REST API. Product and category data is stored in PostgreSQL, and Flyway creates and seeds the database schema on startup.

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
Quarkus REST resource
    │
    ▼
Product service → JPA repository
    │
    ▼
PostgreSQL (quarkus schema)
```

Flyway applies the database migrations at startup. The catalogue contains 20 seeded products across four categories. The API stores image paths, not host-specific URLs. Angular combines each path with its configured Garage image base URL; Garage serves the image files separately.

## API

| Method | Path            | Description                                   |
| ------ | --------------- | --------------------------------------------- |
| `GET`  | `/api/products` | Returns all products ordered by ascending ID. |

Example:

```bash
curl http://localhost:8081/api/products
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

The API currently provides this read-only endpoint; it does not expose product mutation or cart endpoints. When accessed directly, the root path `/` redirects to Swagger UI at `/q/swagger-ui/`, and OpenAPI JSON is available at `/q/openapi?format=json`. The shared catalogue contract and compatibility checks are described in the [backend README](../README.md#shared-api-contract). The API returns an image path; the Angular app resolves it against its configured Garage image base URL.

## Project Structure

```text
src/
├── main/
│   ├── java/tech/draaisma/products/
│   │   ├── Category.java
│   │   ├── Product.java
│   │   ├── ProductsResource.java
│   │   ├── ProductRepository.java
│   │   └── ProductService.java
│   └── resources/
│       ├── application.properties
│       └── db/migration/
│           ├── V1__create_product_tables.sql
│           └── V2__seed_products.sql
└── test/
    └── java/tech/draaisma/products/ProductsResourceTest.java
Dockerfile
pom.xml
mvnw
```

## Tech Stack

| Layer             | Technology                       |
| ----------------- | -------------------------------- |
| Framework         | Quarkus 4.0.2.1                  |
| Language          | Java 27                          |
| Build             | Maven wrapper                    |
| Persistence       | Hibernate ORM, Jakarta Persistence |
| Database          | PostgreSQL                       |
| Schema management | Flyway                           |
| Tests             | JUnit 5, REST Assured, HSQLDB    |
| Container runtime | Eclipse Temurin 27 JRE           |

## Running Locally

**Prerequisites:** JDK 27 and PostgreSQL. The default local connection expects a database named `showcase`, user `showcase`, and password `change-me`.

From the Showcase repository root, start the PostgreSQL service:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up -d postgres
```

Then start the API from the Quarkus project directory:

```bash
cd backend/quarkus
./mvnw quarkus:dev
```

The service listens on `http://localhost:8081`. On startup, Flyway creates the `quarkus` schema and applies the product table and seed-data migrations. The API returns relative image paths and does not connect to Garage. To display product images in Angular, start Garage and its image importer; see the [Showcase README](../../README.md).

## Running Tests

```bash
./mvnw test
```

Tests use the test profile with an in-memory HSQLDB database and test-specific Flyway migrations, so a running PostgreSQL instance is not required. The integration test checks the `GET /api/products` response and seeded test data.

## Building

Build the application:

```bash
./mvnw package
```

The packaged application is written to `target/quarkus-app/`.

## Docker Compose

The API is part of the Showcase Compose stack. From the Showcase repository root, build and start Quarkus and its PostgreSQL dependency:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build quarkus
```

The API is available at `http://localhost:8081`. To start the full Showcase stack, including the Angular client and Garage image service, omit the service name:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build
```

Inside Compose, Quarkus connects to PostgreSQL using the `postgres` service name. The Angular service reaches the API at `http://quarkus:8080`.

## Kubernetes deployment

On the default branch, the backend pipeline deploys changed apps to `staging-showcase`. After this app passes staging, `production_quarkus` is a manual promotion of the same image to `showcase`; it also waits for the manual `production_registry_secret` job. Quarkus runs as the internal `ClusterIP` Service `quarkus` on port `8080`, with no Ingress. PostgreSQL is available as `postgres:5432`, and its credentials come from the infrastructure-managed `showcase-postgres` Secret. The API does not require Garage; Angular uses Garage to serve product images. See the [Backend README](../README.md) and [Infrastructure README](../../infrastructure/README.md) for shared deployment prerequisites.

## Configuration

The datasource defaults are suitable for local development. Override them with environment variables:

| Variable                     | Default                                     | Purpose                        |
| ---------------------------- | ------------------------------------------- | ------------------------------ |
| `QUARKUS_DATASOURCE_JDBC_URL`| `jdbc:postgresql://localhost:5432/showcase` | JDBC connection URL             |
| `QUARKUS_DATASOURCE_USERNAME`| `showcase`                                  | Database username               |
| `QUARKUS_DATASOURCE_PASSWORD`| `change-me`                                 | Database password               |
| `QUARKUS_HTTP_PORT`          | `8081` in development                      | HTTP port for local development |
| `QUARKUS_PORT`               | `8081`                                      | Host port published by Compose  |

Compose uses its `APP_DB_NAME`, `APP_DB_USER`, and `APP_DB_PASSWORD` variables to construct the `QUARKUS_DATASOURCE_*` settings; the standalone Quarkus application does not read those `APP_DB_*` variables directly. Flyway manages the `quarkus` schema; Hibernate validates the migrated schema rather than generating tables.

The Compose stack's default database password is `change-me`. It is only a local-development placeholder. The API has no authentication; do not expose it or reuse the sample credentials in a shared or production environment.
