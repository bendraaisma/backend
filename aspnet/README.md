# Showcase ASP.NET Core Products API

The ASP.NET Core 11 API implements the same read-only product catalogue contract as the other Showcase backends. Entity Framework Core and Npgsql store its tables in PostgreSQL's `aspnet` schema.

## API

```http
GET /api/products
```

Products are returned ordered by ID with `id`, `title`, `price`, `description`, `category`, `image`, and a nested `rating` object. The endpoint is read-only. In development, the OpenAPI document is available at `/openapi/v1.json`.

## Run locally

Requires the .NET 11 SDK and a reachable PostgreSQL database. The default local connection string targets the Showcase database:

```bash
dotnet run --project AspNetBackend.csproj --launch-profile http
```

The application applies its EF Core migration at startup. The connection string can be overridden with the `ConnectionStrings__Products` environment variable.

## Docker

From the Showcase repository root:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build aspnet
```

Compose exposes the API at <http://localhost:8085/api/products>. Set `ASPNET_PORT` to change the host port. The container applies the EF Core migration on startup.

## Request example

`AspNetBackend.http` contains requests for the OpenAPI document and the product catalogue.

## Integration tests

The integration tests use a shared in-memory SQLite database and `WebApplicationFactory` to verify the API response shape, product ordering, and read-only behavior. No PostgreSQL server or Docker is required:

```bash
dotnet test tests/AspNetBackend.IntegrationTests.csproj
```
