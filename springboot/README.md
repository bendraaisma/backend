# Showcase Spring Boot API

A Spring Boot service that exposes the Showcase product catalogue over a read-only REST API. Product and category data is stored in PostgreSQL, and Flyway creates and seeds the database schema on startup.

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
Spring Boot REST controller
    │
    ▼
Product service → Spring Data JPA repository
    │
    ▼
PostgreSQL (springboot schema)
```

Flyway applies the database migrations at startup. The catalogue contains 20 seeded products across four categories. The API stores image paths, not host-specific URLs. Angular combines each path with its configured Garage image base URL; Garage serves the image files separately.

## API

| Method | Path            | Description                                      |
| ------ | --------------- | ------------------------------------------------ |
| `GET`  | `/api/products` | Returns all products ordered by ascending ID.    |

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

| Field         | Type   | Description                              |
| ------------- | ------ | ---------------------------------------- |
| `id`          | number | Product identifier                       |
| `title`       | string | Product title                            |
| `price`       | number | Product price                            |
| `description` | string | Product description                      |
| `category`    | string | Category name                            |
| `image`       | string | Relative path to the product image        |
| `rating`      | object | Rating with numeric `rate` and `count`   |

The API currently provides this read-only endpoint; it does not expose product mutation or cart endpoints.
The API returns an image path; the Angular app resolves it against its configured Garage image base URL.

## Project Structure

```text
src/
├── main/
│   ├── java/tech/draaisma/
│   │   ├── ShowcastApplication.java
│   │   └── products/
│   │       ├── Category.java
│   │       ├── Product.java
│   │       ├── ProductRepository.java
│   │       ├── ProductRestController.java
│   │       └── ProductService.java
│   └── resources/
│       ├── application.properties
│       └── db/migration/
│           ├── V1__create_product_tables.sql
│           └── V2__seed_products.sql
└── test/
    ├── java/tech/draaisma/ShowcastApplicationTests.java
    └── resources/
        ├── application-test.properties
        └── db/test-migration/
Dockerfile
build.gradle
gradlew
```

## Tech Stack

| Layer              | Technology                                      |
| ------------------ | ----------------------------------------------- |
| Framework          | Spring Boot 4.2                                 |
| Language           | Java 27                                         |
| Build              | Gradle 9.9.3 wrapper                            |
| Persistence        | Spring Data JPA, Hibernate                      |
| Database           | PostgreSQL                                      |
| Schema management  | Flyway                                          |
| Tests              | JUnit 5, Spring MVC Test, HSQLDB                |
| Container runtime  | Eclipse Temurin 27 JRE                          |

## Running Locally

**Prerequisites:** JDK 27 and PostgreSQL. The default local connection expects a database named `showcase`, user `showcase`, and password `change-me`.

From the Showcase repository root, start the PostgreSQL service:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up -d postgres
```

Then start the API from the Spring Boot project directory:

```bash
cd backend/springboot
./gradlew bootRun
```

The service listens on `http://localhost:8080`. On startup, Flyway creates the `springboot` schema and applies the product table and seed-data migrations. The API returns relative image paths and does not connect to Garage. To display product images in Angular, start Garage and its image importer; see the [Showcase README](../../README.md) for image URL and hostname details.

## Running Tests

```bash
./gradlew test
```

Tests use the `test` profile with an in-memory HSQLDB database and test-specific Flyway migrations, so a running PostgreSQL instance is not required. The integration test checks the `GET /api/products` response, including its JSON shape and seeded test data.

## Building

Build the executable Spring Boot JAR:

```bash
./gradlew bootJar
```

The JAR is written to `build/libs/`.

## Docker Compose

The API is part of the Showcase Compose stack. From the Showcase repository root, build and start Spring Boot and its PostgreSQL dependency:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build springboot
```

The API is available at `http://localhost:8080`. To start the full Showcase stack, including the Angular client and Garage image service, omit the service name:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build
```

Inside Compose, Spring Boot connects to PostgreSQL using the `postgres` service name. The Angular service reaches the API at `http://springboot:8080`.

The Dockerfile builds the application with Eclipse Temurin 27 JDK and runs the JAR in a smaller Temurin 27 JRE image as the unprivileged user `10001`.

## Kubernetes deployment

On the default branch, the backend pipeline deploys changed apps to `staging-showcase`. After this app passes staging, `production_springboot` is a manual promotion of the same image to `showcase`; it also waits for the manual `production_registry_secret` job. Spring Boot runs as the internal `ClusterIP` Service `springboot` on port `8080`, with no Ingress. PostgreSQL is available as `postgres:5432`, and its credentials come from the infrastructure-managed `showcase-postgres` Secret. The API does not require Garage; Angular uses Garage to serve product images. See the [Backend README](../README.md) and [Infrastructure README](../../infrastructure/README.md) for shared deployment prerequisites.

## Configuration

The datasource defaults are suitable for local development. Override them with environment variables:

| Variable                     | Default                                      | Purpose                         |
| ---------------------------- | -------------------------------------------- | ------------------------------- |
| `SPRING_DATASOURCE_URL`      | `jdbc:postgresql://localhost:5432/showcase`  | JDBC connection URL             |
| `SPRING_DATASOURCE_USERNAME` | `showcase`                                   | Database username               |
| `SPRING_DATASOURCE_PASSWORD` | `change-me`                                  | Database password               |
| `APP_DB_NAME`                | `showcase`                                   | Database name used in the default URL |
| `APP_DB_USER`                | `showcase`                                   | Fallback database username      |
| `APP_DB_PASSWORD`            | `change-me`                                  | Fallback database password     |

The explicit `SPRING_DATASOURCE_*` variables take precedence over their `APP_DB_*` fallbacks. Hibernate validates the schema created by Flyway rather than generating tables.

The Compose stack's default database password is `change-me`. It is only a local-development placeholder. The API has no authentication; do not expose it or reuse the sample credentials in a shared or production environment.
