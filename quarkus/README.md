# Showcase Quarkus API

A Quarkus implementation of the Showcase product catalogue API. It exposes the same read-only endpoint and response format as the Spring Boot service, while managing its own PostgreSQL schema and seed data.

## API

| Method | Path | Description |
| ------ | ---- | ----------- |
| `GET` | `/api/products` | Returns all products ordered by ascending ID. |

```bash
curl http://localhost:8081/api/products
```

The JSON response contains `id`, `title`, `price`, `description`, `category`, `image`, and a nested `rating` object with `rate` and `count`. Category is serialized as a string, matching the Spring Boot API. Product image URLs point to Garage; the API does not serve image files itself.

## Database and Migrations

Quarkus owns its catalogue data in the PostgreSQL `quarkus` schema. Flyway applies the migrations in `src/main/resources/db/migration/` at startup:

- `V1__create_product_tables.sql` creates the category and product tables.
- `V2__seed_products.sql` inserts the same 20 products and four categories used by the Spring Boot implementation.

Hibernate validates the schema created by Flyway. The `springboot` schema and its migrations are independent; each backend seeds and queries its own schema.

## Project Structure

```text
src/
├── main/
│   ├── java/tech/draaisma/products/
│   │   ├── Category.java
│   │   ├── Product.java
│   │   ├── ProductRepository.java
│   │   ├── ProductResource.java
│   │   └── ProductService.java
│   └── resources/
│       ├── application.properties
│       └── db/migration/
│           ├── V1__create_product_tables.sql
│           └── V2__seed_products.sql
└── test/java/tech/draaisma/products/
    ├── ProductResourceTest.java
    └── ProductResourceIT.java
Dockerfile
pom.xml
mvnw
```

## Tech Stack

| Layer | Technology |
| ----- | ---------- |
| Framework | Quarkus 4 |
| Language | Java 27 |
| REST and JSON | Quarkus REST with Jackson |
| Persistence | Hibernate ORM |
| Database | PostgreSQL |
| Schema management | Flyway |
| Tests | JUnit 5, REST Assured, Quarkus test harness, PostgreSQL Dev Services |
| Build | Maven wrapper |

## Running Locally

**Prerequisites:** JDK 27 and PostgreSQL. The default development connection uses database `showcase`, username `showcase`, and password `change-me`.

From the Showcase repository root, start PostgreSQL:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up -d postgres
```

From this Quarkus project directory, start dev mode:

```bash
./mvnw quarkus:dev
```

The API listens at `http://localhost:8081`, leaving port 8080 available for Spring Boot. Quarkus runs its Flyway migrations at startup.

## Running Tests

```bash
./mvnw test
```

`ProductResourceTest` starts the Quarkus application, uses PostgreSQL Dev Services for an isolated test database, runs the migrations and seed data, then calls `GET /api/products`. It verifies the returned product count, ordering, category JSON, and nested rating fields. Docker must be available for the test database.

To also run the packaged-mode integration test:

```bash
./mvnw verify -DskipITs=false
```

## Docker Compose

From the Showcase repository root, build and start Quarkus with PostgreSQL:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build quarkus
```

The API is available at `http://localhost:8081/api/products`. The Compose service connects to PostgreSQL using the `postgres` service name and runs its own migrations at startup. Set `QUARKUS_PORT` to change the host port. The container is built with a Java 27 JDK and runs on a Java 27 JRE as the unprivileged user `10001`.

## Configuration

| Variable | Default | Purpose |
| -------- | ------- | ------- |
| `QUARKUS_DATASOURCE_JDBC_URL` | `jdbc:postgresql://localhost:5432/showcase` | JDBC URL for dev and production |
| `QUARKUS_DATASOURCE_USERNAME` | `showcase` | Database username |
| `QUARKUS_DATASOURCE_PASSWORD` | `change-me` | Database password |
| `QUARKUS_HTTP_PORT` | `8081` in dev mode | Quarkus HTTP port in dev mode |
| `QUARKUS_PORT` | `8081` | Host port in Docker Compose |

The datasource settings can also be supplied through the Showcase Compose variables `APP_DB_NAME`, `APP_DB_USER`, and `APP_DB_PASSWORD`. These defaults are for local development only; the API does not provide authentication.
