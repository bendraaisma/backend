# Showcase Spring Boot API

A Spring Boot service that exposes the Showcase product catalogue over a read-only REST API. Product and category data is stored in PostgreSQL, and Flyway creates and seeds the database schema on startup.

## Table of Contents

- [Architecture](#architecture)
- [API](#api)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)
- [Groq API Key](#groq-api-key)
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
| `POST` | `/api/ai/chat` | Classifies a product question and returns a response with matching catalog products. |
| `GET`  | `/api/ai/status` | Returns the current AI provider availability state. |

The AI endpoints use Groq's OpenAI-compatible chat completions API. The assistant classifies each
latest user message before processing it, searches products through the Spring Data repository, and
returns catalog-backed product cards. Conversations are kept by the client and are not persisted.
Angular and Ionic use `/api/springboot/ai/chat` and `/api/springboot/ai/status` through the
development proxies or Nginx, which rewrite them to the Spring Boot controller paths above.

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

The product API is read-only; it does not expose product mutation or cart endpoints.
The API returns an image path; the Angular app resolves it against its configured Garage image base URL.
The root path `/` redirects to Swagger UI at `/swagger-ui/index.html`; OpenAPI JSON is at `/v3/api-docs`.
The document also includes the Spring-specific AI endpoints. CI compares the catalogue
portion against the [shared contract](../api-contract/openapi.yaml).

## Project Structure

```text
src/
├── main/
│   ├── java/tech/draaisma/
│   │   ├── ShowcaseApplication.java
│   │   └── products/
│   │       ├── Category.java
│   │       ├── Product.java
│   │       ├── ProductRepository.java
│   │       ├── ProductsController.java
│   │       ├── ProductService.java
│   │       └── ai/                      # Assistant, provider, status, and search tool
│   └── resources/
│       ├── application.properties
│       └── db/migration/
│           ├── V1__create_product_tables.sql
│           └── V2__seed_products.sql
└── test/
    ├── java/tech/draaisma/              # Product and assistant tests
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

## Groq API Key

To enable the Product Assistant when running with Gradle or Docker Compose, set
`GROQ_API_KEY` in your Bash terminal before starting the application:

```bash
read -rs -p "Groq API key: " GROQ_API_KEY; echo
export GROQ_API_KEY
```

Enter the key at the prompt. It will not be displayed or saved in shell history. Run one of
the commands below in the same terminal. Do not commit the key to the repository.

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
Concurrent chat and status tests use a local mock AI provider, so they do not need a Groq API key.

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

On the default branch, the backend pipeline deploys changed apps to `staging-showcase`. After this app passes staging, `production_springboot` is a manual promotion of the same image to `showcase`; it also waits for the manual `production_registry_secret` job. Spring Boot runs as the internal `ClusterIP` Service `springboot` on port `8080`, with no Ingress. PostgreSQL credentials come from the infrastructure-managed `showcase-postgres` Secret, and the optional Groq API key comes from `showcase-application-secrets`. The API does not require Garage; Angular uses Garage to serve product images. See the [Backend README](../README.md) and [Infrastructure README](../../infrastructure/README.md) for shared deployment prerequisites.

Set `GROQ_API_KEY` in the infrastructure project's GitLab CI/CD variables, not just the backend project. The infrastructure deployment creates the Secret; changing the variable requires rerunning that deployment and restarting Spring Boot. The [infrastructure instructions](../../infrastructure/README.md#kubernetes-deployment) describe environment scopes and the empty-key behavior.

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

| Variable | Default | Purpose |
| --- | --- | --- |
| `AI_ENABLED` | `true` | Enables the assistant API; set to `false` to disable it. |
| `GROQ_API_KEY` | *(empty)* | Server-side Groq API key. Never configure this in Angular. |
| `AI_BASE_URL` | `https://api.groq.com/openai/v1` | OpenAI-compatible provider API base URL. |
| `AI_MODEL` | `openai/gpt-oss-120b` | Chat completion model. |
| `AI_REPLAY_REASONING_CONTENT` | `false` | Replay model reasoning in tool-call history. Groq requires this to remain `false`; other providers may require `true`. |
| `AI_RESPONSE_TIMEOUT` | `30s` | Spring AI provider request timeout. |
| `AI_MAXIMUM_CONVERSATION_CONTEXT` | `20` | Maximum messages sent to the model. |
| `AI_STATUS_REFRESH_INTERVAL` | `5m` | Minimum interval between availability probes while offline and checks while online. |
| `AI_RATE_LIMIT_COOLDOWN` | `1m` | Fallback cooldown when the provider omits retry headers. |
| `AI_MAXIMUM_TOOL_ITERATIONS` | `3` | Maximum product-tool calls in a chat request. |

Without a key, the status endpoint reports the assistant as unavailable and chat requests do not
call the provider. In local development, provide `GROQ_API_KEY` in the environment before starting
the Spring Boot service or Compose stack. The integration uses Spring AI's `ChatClient` and its
bounded tool-calling advisor with Groq's OpenAI-compatible API. Both `app.ai.api-key` (the
availability check) and `spring.ai.openai.api-key` (the provider client) read this same environment
variable; the key only needs to be configured once.

If the assistant is unavailable, check the Spring Boot logs for an invalid availability probe
or a provider HTTP status. For Compose, run
`docker compose -f infrastructure/development/docker/docker-compose.yml logs springboot` from
the repository root. Provider response bodies and API keys are not included in these diagnostic logs.
Business logs show catalog retrieval, AI classification, search results, and availability changes
without including conversation text or search criteria values.
Normal progress is logged at INFO; rejected criteria and provider interruptions at WARN; unexpected
catalog or probe failures at ERROR. Repeated cached status checks are not logged.
Rejected product-search criteria include a reason code, such as `INVALID_LIMIT` or
`INVALID_PRICE_RANGE`, without logging the rejected values.
If the model supplies an invalid result limit, it receives a fixed correction message and can retry
within the configured tool-call limit. If it does not correct the limit, the assistant reports that
the search could not be completed. Other product-search failures return HTTP 500 without sending
the error to the model; the backend logs the failure without search values or SQL.

The Compose stack's default database password is `change-me`. It is only a local-development placeholder. The API has no authentication; do not expose it or reuse the sample credentials in a shared or production environment.
