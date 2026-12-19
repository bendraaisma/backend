# Showcase Backend APIs

This repository contains seven implementations of the Showcase read-only product catalogue API. Each service exposes `GET /api/products` and stores its catalogue in PostgreSQL using its own schema and migrations. Spring Boot also implements the Product Assistant at `/api/ai/status` and `/api/ai/chat`.

## Implementations

- [Spring Boot](springboot/README.md)
- [Quarkus](quarkus/README.md)
- [Micronaut](micronaut/README.md)
- [Django](jango/README.md)
- [FastAPI](fast/README.md)
- [ASP.NET Core](aspnet/README.md)
- [NestJS](nestjs/README.md)

Each service README includes its setup, configuration, build, and test instructions.
When accessed directly, each backend's root path `/` redirects to its Swagger UI.
All backend Dockerfiles use this repository as their build context. For a standalone image build,
run `docker build -f <app>/Dockerfile .` from the backend directory (use `jango` for Django).
Each backend maintains its own API documentation; CI compares it against the shared contract.

## Shared API contract

The [OpenAPI contract](api-contract/openapi.yaml) describes the common catalogue endpoint.
It is kept in this repository because backend CI and builds check out this submodule independently
of the showcase root. The catalogue is unauthenticated and read-only; search and filtering happen
in the clients. Spring Boot's AI endpoints are an implementation-specific extension, not part of
the common contract. Error bodies are not yet standardized between frameworks.

The contract is linted with Redocly in CI. Django's local document and the generated documents
for Spring Boot, Quarkus, Micronaut, FastAPI, ASP.NET Core and NestJS are compared against it in
both directions, with regression tests for representative incompatible changes. Equivalent
nullable unions are normalized before comparison. Django also validates actual catalogue
responses against its local schema. Micronaut's generated document includes locally maintained
schemas, so the comparison alone does not establish runtime conformance.

| Implementation | Framework version | Existing application endpoints | Documentation status |
| --- | --- | --- | --- |
| Spring Boot | 4.2.0 | Catalogue; AI status and chat | OpenAPI and Swagger UI; catalogue contract checked |
| Quarkus | 4.0.1 | Catalogue | OpenAPI and Swagger UI; contract checked |
| Micronaut | 5.2.8 | Catalogue | OpenAPI and Swagger UI; contract checked |
| Django | 6.1.4 | Catalogue | Local OpenAPI and Swagger UI; contract and response schema checked |
| FastAPI | 0.165.2 | Catalogue | OpenAPI and Swagger UI; contract checked |
| ASP.NET Core | 11.0 | Catalogue | OpenAPI and Swagger UI; contract checked |
| NestJS | 12.6.3 | Catalogue | OpenAPI and Swagger UI; contract checked |

Catalogue operations require no authentication and return the full list without server-side
pagination. None of the catalogue APIs currently provide product-by-ID, mutation, or public
search/filter endpoints. See each service README for its direct documentation URLs. The Angular
frontend also provides a central API Explorer at `/api-explorer/`; it fetches each backend's
document through the frontend proxy and routes interactive requests to the selected backend.

To run the FastAPI contract check locally:

```bash
cd fast
uv run --group dev python -c "import json; from fast.main import app; print(json.dumps(app.openapi()))" > openapi.generated.json
cd ../api-contract
npm ci
npm run lint
npm run check:fast
npm run test:diff
```

The generated file is ignored by Git and can be removed after the check.
To check Quarkus, run `./mvnw test` in `quarkus/`, then run `npm run check:quarkus` in
`api-contract/`. Its generated files remain in the ignored `quarkus/target/` directory.

## Snyk monitoring

The default-branch pipeline monitors each changed backend's dependencies in a
Snyk project named `${CI_PROJECT_PATH_SLUG}-<app>`, matching SonarQube.
Changes to `.gitlab-ci.yml` run all seven monitoring jobs.
Python jobs generate production requirements from the checked-in `uv.lock` files. Monitoring jobs
are non-blocking; inspect job warnings for failures. The CLI and Python `uv` versions are
pinned in the pipeline.

Set a masked, protected `SNYK_TOKEN` GitLab CI/CD variable with access to the intended
Snyk organization. Optionally set `SNYK_CFG_ORG` to select an organization explicitly.
The runner needs access to Snyk, its CLI download, and the relevant dependency registries.
Named scans can create new projects rather than rename older CLI projects; existing
projects and their history remain until removed in Snyk.

## CI registry

Kaniko pushes images and cache layers to `gitlab-registry.gitlab.svc.cluster.local:5000` by default. Override `PUSH_REGISTRY` with another HTTP registry address if needed. The runner must resolve and reach this Service, and it must use the same registry and storage as `CI_REGISTRY` because scans and deployments still pull via the public address.

The internal connection uses unencrypted HTTP, exposing registry traffic and authentication tokens to the cluster network; use a trusted network or configure TLS and remove `--insecure-registry`. The runner must also reach the registry's authentication endpoint. Verify that upload and storage redirects do not send large uploads through the public proxy; GitLab's registry chart supports `registry.relativeurls` for relative upload URLs.

## Kubernetes deployment

The GitLab pipeline includes Auto DevOps. App-specific build, test, and container-scanning jobs run when files in that app's directory change. A change to `.gitlab-ci.yml` runs those jobs for all seven apps. Changes to `api-contract/` run all seven builds, tests, and contract checks; changes to `.dockerignore` run all seven builds. Contract-only and `.dockerignore`-only changes do not trigger container-scanning jobs. Auto DevOps source/dependency security jobs remain enabled, while its Code Quality job is disabled in favor of SonarQube. The template's generic single-app build, test, container scan, and deployment jobs are replaced by app-specific jobs.

On the default branch, selected apps deploy automatically to the `staging-showcase` namespace. Their matching `production_<app>` job is a manual promotion, available only after that app deploys successfully to staging; it deploys the same commit image to the `showcase` namespace. The manual `production_registry_secret` job must also complete before a production app can deploy. Both environments use internal `ClusterIP` Services and create no Ingress, so the frontend Nginx service reaches them by Kubernetes Service name. The generic Auto DevOps deployment/review jobs and DAST/browser/load performance scans remain disabled.

Configure a GitLab Deploy Token named `gitlab-deploy-token` with `read_registry` so GitLab exposes `CI_DEPLOY_USER` and `CI_DEPLOY_PASSWORD` to the backend jobs and Kubernetes can pull images after the CI job ends. The infrastructure project provisions PostgreSQL and creates the `showcase-postgres` Secret in each namespace; run its staging deployment before staging backend apps and manually promote its production deployment before promoting production apps. The backend pipeline injects each app's PostgreSQL connection settings from that Secret and configures Django with the environment's secret key and allowed hosts. Backend apps do not require Garage; the Angular frontend uses Garage to serve product images. Both namespaces must exist before their deployment jobs run.

## SonarQube analysis

The default-branch pipeline analyzes each changed application as a separate SonarQube project. Project keys and display names use `${CI_PROJECT_PATH_SLUG}` followed by `-springboot`, `-quarkus`, `-micronaut`, `-django`, `-fast`, `-aspnet`, or `-nestjs`. Changing `.gitlab-ci.yml` runs all seven analyses. Community Build does not analyze other branches or merge requests. Analysis failures do not block the pipeline, and these jobs do not wait for the quality gate.

Each app's test job publishes JUnit results for GitLab's Tests tab, a line coverage percentage, and a coverage report for merge request annotations. Java jobs use JaCoCo (GitLab 17.6 or later); the other jobs use Cobertura. The corresponding SonarQube job downloads the report from its test job and imports JaCoCo, Python coverage XML, OpenCover, or LCOV as appropriate. Reports cover the tests already run in CI, not every possible local or end-to-end test.

| App | Local coverage command (run from the app directory) | Report |
| --- | --- | --- |
| Spring Boot, Micronaut | `./gradlew test jacocoTestReport` | `build/reports/jacoco/test/` |
| Quarkus | `./mvnw test` | `target/jacoco-report/` |
| Django | `uv sync --group dev` then `uv run --group dev coverage run --source=src,config --omit='*/tests.py,*/test_*.py' manage.py test products --testrunner=xmlrunner.extra.djangotestrunner.XMLTestRunner` and `uv run --group dev coverage xml` | `coverage.xml` |
| FastAPI | `uv sync --group dev` then `uv run --group dev coverage run --source=src -m xmlrunner discover -s tests -o test-results -v` and `uv run --group dev coverage xml` | `coverage.xml` |
| ASP.NET | `dotnet test tests/AspNetBackend.IntegrationTests.csproj --logger "junit;LogFilePath=$PWD/TestResults/junit.xml" -p:CollectCoverage=true '-p:ExcludeByFile=**/obj/**/*.cs' '-p:CoverletOutputFormat=cobertura%2copencover' "-p:CoverletOutput=$PWD/coverage/"` | `coverage/` |
| NestJS | `npm run test:e2e -- --coverage --reporter=default --reporter=junit --outputFile.junit=test-results/junit.xml` | `coverage/` |

Set `SONAR_HOST_URL` and a masked, protected `SONAR_TOKEN` in GitLab CI/CD variables. Because one token is used for seven projects, use a global analysis token with permission to analyze all projects; create the projects in SonarQube first or grant the token's user permission to create them. The runner must reach SonarQube and the scanner package registries.
