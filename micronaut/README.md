# Showcase Micronaut API

A Micronaut service that exposes the Showcase product catalogue over a read-only REST API. Product and category data is stored in PostgreSQL, and Flyway creates and seeds the database schema on startup.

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
Micronaut controller
    │
    ▼
Product service → JPA repository
    │
    ▼
PostgreSQL (micronaut schema)
```

Flyway applies the database migrations at startup. The catalogue contains 20 seeded products across four categories. The API stores image paths, not host-specific URLs. Angular combines each path with its configured Garage image base URL; Garage serves the image files separately.

## API

| Method | Path            | Description                                   |
| ------ | --------------- | --------------------------------------------- |
| `GET`  | `/api/products` | Returns all products ordered by ascending ID. |

Example:

```bash
curl http://localhost:8080/api/products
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

The root path `/` redirects to Swagger UI at `/swagger-ui/index.html`; OpenAPI JSON is at
`/swagger/showcase-product-catalogue-api-1.2.0.json`. Micronaut generates the document from
application annotations and the local [openapi.yaml](openapi.yaml) schemas.
CI compares the generated document with the [shared contract](../api-contract/openapi.yaml);
runtime behavior is covered separately by integration tests. The Docker build context is the
`backend` directory.

## Project Structure

```text
src/
├── main/
│   ├── java/tech/draaisma/products/
│   │   ├── Category.java
│   │   ├── Product.java
│   │   ├── ProductsController.java
│   │   ├── ProductRepository.java
│   │   └── ProductService.java
│   └── resources/
│       ├── application.properties
│       └── db/migration/
│           ├── V1__create_product_tables.sql
│           └── V2__seed_products.sql
└── test/
    ├── java/tech/draaisma/products/ProductsControllerTest.java
    └── resources/
        ├── application-test.properties
        └── db/test-migration/
Dockerfile
build.gradle.kts
gradlew
```

## Tech Stack

| Layer             | Technology                          |
| ----------------- | ----------------------------------- |
| Framework         | Micronaut 5.2.10                    |
| Language          | Java 25                              |
| Build             | Gradle wrapper                       |
| Persistence       | Hibernate, Jakarta Persistence       |
| Database          | PostgreSQL                           |
| Schema management | Flyway                               |
| Tests             | JUnit 5, HSQLDB                      |
| Container runtime | Eclipse Temurin 25 JRE               |

## Running Locally

**Prerequisites:** JDK 25 and PostgreSQL. The default local connection expects a database named `showcase`, user `showcase`, and password `change-me`.

From the Showcase repository root, start the PostgreSQL service:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up -d postgres
```

Then start the API from the Micronaut project directory:

```bash
cd backend/micronaut
./gradlew run
```

The service listens on `http://localhost:8080`. On startup, Flyway creates the `micronaut` schema and applies the product table and seed-data migrations. The API returns relative image paths and does not connect to Garage. To display product images in Angular, start Garage and its image importer; see the [Showcase README](../../README.md).

## Running Tests

```bash
./gradlew test
```

Tests use an in-memory HSQLDB database and test-specific Flyway migrations, so a running PostgreSQL instance is not required. The integration test checks the `GET /api/products` response and seeded test data.

## Building

Build the executable shadow JAR:

```bash
./gradlew shadowJar
```

The JAR is written to `build/libs/`.

Gradle verifies dependency and plugin checksums against `gradle/verification-metadata.xml`.
When updating dependencies, regenerate the metadata with
`./gradlew --no-daemon --refresh-dependencies --write-verification-metadata sha256 shadowJar test jacocoTestReport`
and review the changes against trusted publisher checksums before accepting them.
Generated checksums record the artifacts Gradle downloaded; they do not independently
establish those artifacts' authenticity.

## Docker Compose

The API is part of the Showcase Compose stack. From the Showcase repository root, build and start Micronaut and its PostgreSQL dependency:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build micronaut
```

The API is available at `http://localhost:8082`. To start the full Showcase stack, including the Angular client and Garage image service, omit the service name:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build
```

Inside Compose, Micronaut connects to PostgreSQL using the `postgres` service name. The Angular service reaches the API at `http://micronaut:8080`.

## Kubernetes deployment

On the default branch, the backend pipeline deploys changed apps to `staging-showcase`. After this app passes staging, `production_micronaut` is a manual promotion of the same image to `showcase`; it also waits for the manual `production_registry_secret` job. Micronaut runs as the internal `ClusterIP` Service `micronaut` on port `8080`, with no Ingress. PostgreSQL is available as `postgres:5432`, and its credentials come from the infrastructure-managed `showcase-postgres` Secret. The API does not require Garage; Angular uses Garage to serve product images. See the [Backend README](../README.md) and [Infrastructure README](../../infrastructure/README.md) for shared deployment prerequisites.

## Configuration

The datasource defaults are suitable for local development. Override them with environment variables:

| Variable                       | Default                                        | Purpose                       |
| ------------------------------ | ---------------------------------------------- | ----------------------------- |
| `DATASOURCES_DEFAULT_URL`       | `jdbc:postgresql://localhost:5432/showcase`    | JDBC connection URL            |
| `DATASOURCES_DEFAULT_USERNAME`  | `showcase`                                     | Database username              |
| `DATASOURCES_DEFAULT_PASSWORD`  | `change-me`                                    | Database password              |
| `APP_DB_NAME`                  | `showcase`                                     | Database name used in the URL  |
| `APP_DB_USER`                  | `showcase`                                     | Fallback database username     |
| `APP_DB_PASSWORD`              | `change-me`                                    | Fallback database password     |
| `MICRONAUT_SERVER_PORT`        | `8080`                                         | HTTP port inside the service   |
| `MICRONAUT_PORT`               | `8082`                                         | Host port published by Compose |

The explicit datasource variables take precedence over their `APP_DB_*` fallbacks. Flyway manages the `micronaut` schema; Hibernate validates the migrated schema rather than generating tables.

The Compose stack's default database password is `change-me`. It is only a local-development placeholder. The API has no authentication; do not expose it or reuse the sample credentials in a shared or production environment.
