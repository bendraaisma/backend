# Showcase ASP.NET Core API

An ASP.NET Core service that exposes the Showcase product catalogue over a read-only REST API. Product and category data is stored in PostgreSQL, and Entity Framework Core applies the database migration on startup.

## Table of Contents

- [Architecture](#architecture)
- [API](#api)
- [Project Structure](#project-structure)
- [Tech Stack](#tech-stack)
- [Running Locally](#running-locally)
- [Running Tests](#running-tests)
- [Building](#building)
- [Docker Compose](#docker-compose)
- [Configuration](#configuration)

## Architecture

```text
Angular client
    │ GET /api/products
    ▼
ASP.NET Core controller
    │
    ▼
Product service → Entity Framework Core DbContext
    │
    ▼
PostgreSQL (aspnet schema)
```

Entity Framework Core applies the database migration at startup. The catalogue contains 20 seeded products across four categories. Product image URLs point to the Showcase Garage image service; the API stores and returns those URLs rather than serving image files itself.

## API

| Method | Path            | Description                                   |
| ------ | --------------- | --------------------------------------------- |
| `GET`  | `/api/products` | Returns all products ordered by ascending ID. |

Example:

```bash
curl http://localhost:5171/api/products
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
    "image": "http://showcase-images.web.garage.localhost:3902/81fPKd-2AYL._AC_SL1500_t.png",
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
| `image`       | string | Product image URL                      |
| `rating`      | object | Rating with numeric `rate` and `count` |

The API currently provides this read-only endpoint; it does not expose product mutation or cart endpoints. In Development, OpenAPI is available at `/openapi/v1.json`. The `image` field is a URL served by the Garage web service; the API does not proxy or return the image contents.

## Project Structure

```text
Controllers/
└── ProductsController.cs
Data/
└── ProductDbContext.cs
Migrations/
├── InitialProducts.cs
└── InitialProducts.sql
Models/
├── Category.cs
├── Product.cs
├── ProductRatingResponse.cs
└── ProductResponse.cs
Services/
├── IProductService.cs
└── ProductService.cs
tests/
└── ProductApiIntegrationTests.cs
Program.cs
AspNetBackend.csproj
Dockerfile
```

## Tech Stack

| Layer             | Technology                               |
| ----------------- | ---------------------------------------- |
| Framework         | ASP.NET Core                             |
| Language          | C# / .NET 11                             |
| Persistence       | Entity Framework Core                    |
| Database          | PostgreSQL                               |
| Schema management | Entity Framework Core migrations         |
| Tests             | xUnit, WebApplicationFactory, SQLite     |
| Container runtime | .NET 11 ASP.NET runtime image             |

## Running Locally

**Prerequisites:** .NET 11 SDK and PostgreSQL. The default local connection expects a database named `showcase`, user `showcase`, and password `change-me`.

From the Showcase repository root, start the PostgreSQL service:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up -d postgres
```

Then start the API from the ASP.NET project directory:

```bash
cd backend/aspnet
dotnet run --launch-profile http
```

The service listens on `http://localhost:5171`. On startup, Entity Framework Core creates the `aspnet` schema and applies the product migration. Product image URLs point to Garage at `http://showcase-images.web.garage.localhost:3902`. To load those images in the browser, start the full Compose stack; see the [Showcase README](../../README.md).

## Running Tests

```bash
dotnet test tests/AspNetBackend.IntegrationTests.csproj
```

The integration tests use an in-memory SQLite database through `WebApplicationFactory`; PostgreSQL and Docker are not required.

## Building

Build the API:

```bash
dotnet build AspNetBackend.csproj
```

Build output is written to `bin/`.

## Docker Compose

The API is part of the Showcase Compose stack. From the Showcase repository root, build and start ASP.NET Core and its PostgreSQL dependency:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build aspnet
```

The API is available at `http://localhost:8085`. To start the full Showcase stack, including the Angular client and Garage image service, omit the service name:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build
```

Inside Compose, ASP.NET Core connects to PostgreSQL using the `postgres` service name. The Angular service reaches the API at `http://aspnet:8080`.

## Configuration

The connection string and HTTP port can be configured through environment variables:

| Variable                       | Default                                      | Purpose                       |
| ------------------------------ | -------------------------------------------- | ----------------------------- |
| `ConnectionStrings__Products`  | `Host=localhost;Port=5432;Database=showcase;Username=showcase;Password=change-me` | PostgreSQL connection string |
| `ASPNET_PORT`                  | `8085`                                       | Host port published by Compose |

The application listens on port `8080` inside its container; `ASPNET_PORT` configures only the host port published by Compose. The service creates and uses the `aspnet` schema. The Compose stack's default database password is `change-me`; it is only a local-development placeholder. The API has no authentication; do not expose it or reuse the sample credentials in a shared or production environment.
