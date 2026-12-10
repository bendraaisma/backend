# Showcase Backend APIs

This repository contains seven implementations of the Showcase read-only product catalogue API. Each service exposes `GET /api/products` and stores its catalogue in PostgreSQL using its own schema and migrations.

## Implementations

- [Spring Boot](springboot/README.md)
- [Quarkus](quarkus/README.md)
- [Micronaut](micronaut/README.md)
- [Django](jango/README.md)
- [FastAPI](fast/README.md)
- [ASP.NET Core](aspnet/README.md)
- [NestJS](nestjs/README.md)

Each service README includes its setup, configuration, build, and test instructions.

## Kubernetes deployment

The GitLab pipeline includes Auto DevOps. App-specific build, test, and container-scanning jobs run when files in that app's directory change. A change to `.gitlab-ci.yml` runs those jobs for all seven apps so pipeline changes are validated across each app; unrelated changes do not trigger app builds. Auto DevOps code-quality and source/dependency security jobs remain enabled. The template's generic single-app build, test, container scan, and deployment jobs are replaced by app-specific jobs.

On the default branch, selected apps deploy automatically to the `staging-showcase` namespace. Their matching `production_<app>` job is a manual promotion, available only after that app deploys successfully to staging; it deploys the same commit image to the `showcase` namespace. The manual `production_registry_secret` job must also complete before a production app can deploy. Both environments use internal `ClusterIP` Services and create no Ingress, so the frontend Nginx service reaches them by Kubernetes Service name. The generic Auto DevOps deployment/review jobs and DAST/browser/load performance scans remain disabled.

Configure a GitLab Deploy Token with `read_registry` so Kubernetes can pull backend images in both namespaces after the CI job ends. The infrastructure project provisions PostgreSQL and creates the `showcase-postgres` Secret in each namespace; run its staging deployment before staging backend apps and manually promote its production deployment before promoting production apps. The backend pipeline injects each app's PostgreSQL connection settings from that Secret and configures Django with the environment's secret key and allowed hosts. Backend apps do not require Garage; the Angular frontend uses Garage to serve product images. Both namespaces must exist before their deployment jobs run.
