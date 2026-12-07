## Micronaut 5.2.8 Documentation

- [User Guide](https://docs.micronaut.io/5.2.8/guide/index.html)
- [API Reference](https://docs.micronaut.io/5.2.8/api/index.html)
- [Configuration Reference](https://docs.micronaut.io/5.2.8/guide/configurationreference.html)
- [Micronaut Guides](https://guides.micronaut.io/index.html)
---

- [Shadow Gradle Plugin](https://gradleup.com/shadow/)
- [Micronaut Gradle Plugin documentation](https://micronaut-projects.github.io/micronaut-gradle-plugin/latest/)
- [GraalVM Gradle Plugin documentation](https://graalvm.github.io/native-build-tools/latest/gradle-plugin.html)
## Feature jdbc-hikari documentation


- [Micronaut Hikari JDBC Connection Pool documentation](https://micronaut-projects.github.io/micronaut-sql/latest/guide/index.html#jdbc)


## Feature test-resources documentation


- [Micronaut Test Resources documentation](https://micronaut-projects.github.io/micronaut-test-resources/latest/guide/)


## Feature lombok documentation


- [Micronaut Project Lombok documentation](https://docs.micronaut.io/latest/guide/index.html#lombok)


- [https://projectlombok.org/features/all](https://projectlombok.org/features/all)

## Product API

Micronaut implements the same read-only catalogue contract as the Spring Boot and Quarkus services:

```text
GET /api/products
```

The endpoint returns products ordered by ID using the shared response shape: title, price, description, category name, image URL, and rating. Micronaut owns the PostgreSQL `micronaut` schema. Flyway applies the migrations in `src/main/resources/db/migration/` to create and seed its catalogue.

### Local development

Use JDK 27 (selected by `.sdkmanrc`). The service listens on port `8080` by default and connects to the local `showcase` PostgreSQL database. Override the datasource with `DATASOURCES_DEFAULT_URL`, `DATASOURCES_DEFAULT_USERNAME`, and `DATASOURCES_DEFAULT_PASSWORD`.

```bash
./gradlew run
curl http://localhost:8080/api/products
```

Run the API with PostgreSQL through the Showcase Compose stack from the repository root:

```bash
docker compose -f infrastructure/development/docker/docker-compose.yml up --build micronaut
```

The API is exposed at `http://localhost:8082/api/products` in Compose. `MICRONAUT_PORT` changes the host port.

### Tests

Tests use an in-memory HSQLDB database and isolated Flyway migrations:

```bash
./gradlew test
```

## Feature serialization-jackson documentation


- [Micronaut Serialization Jackson Core documentation](https://micronaut-projects.github.io/micronaut-serialization/latest/guide/)


## Feature hibernate-jpa documentation


- [Micronaut Hibernate JPA documentation](https://micronaut-projects.github.io/micronaut-sql/latest/guide/index.html#hibernate)


## Feature micronaut-aot documentation


- [Micronaut AOT documentation](https://micronaut-projects.github.io/micronaut-aot/latest/guide/)


