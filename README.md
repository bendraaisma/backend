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

## CI registry

Kaniko pushes images and cache layers to `gitlab-registry.gitlab.svc.cluster.local:5000` by default. Override `PUSH_REGISTRY` with another HTTP registry address if needed. The runner must resolve and reach this Service, and it must use the same registry and storage as `CI_REGISTRY` because scans and deployments still pull via the public address.

The internal connection uses unencrypted HTTP, exposing registry traffic and authentication tokens to the cluster network; use a trusted network or configure TLS and remove `--insecure-registry`. The runner must also reach the registry's authentication endpoint. Verify that upload and storage redirects do not send large uploads through the public proxy; GitLab's registry chart supports `registry.relativeurls` for relative upload URLs.

## Kubernetes deployment

The GitLab pipeline includes Auto DevOps. App-specific build, test, and container-scanning jobs run when files in that app's directory change. A change to `.gitlab-ci.yml` runs those jobs for all seven apps so pipeline changes are validated across each app; unrelated changes do not trigger app builds. Auto DevOps code-quality and source/dependency security jobs remain enabled. The template's generic single-app build, test, container scan, and deployment jobs are replaced by app-specific jobs.

On the default branch, selected apps deploy automatically to the `staging-showcase` namespace. Their matching `production_<app>` job is a manual promotion, available only after that app deploys successfully to staging; it deploys the same commit image to the `showcase` namespace. The manual `production_registry_secret` job must also complete before a production app can deploy. Both environments use internal `ClusterIP` Services and create no Ingress, so the frontend Nginx service reaches them by Kubernetes Service name. The generic Auto DevOps deployment/review jobs and DAST/browser/load performance scans remain disabled.

Configure a GitLab Deploy Token named `gitlab-deploy-token` with `read_registry` so GitLab exposes `CI_DEPLOY_USER` and `CI_DEPLOY_PASSWORD` to the backend jobs and Kubernetes can pull images after the CI job ends. The infrastructure project provisions PostgreSQL and creates the `showcase-postgres` Secret in each namespace; run its staging deployment before staging backend apps and manually promote its production deployment before promoting production apps. The backend pipeline injects each app's PostgreSQL connection settings from that Secret and configures Django with the environment's secret key and allowed hosts. Backend apps do not require Garage; the Angular frontend uses Garage to serve product images. Both namespaces must exist before their deployment jobs run.
