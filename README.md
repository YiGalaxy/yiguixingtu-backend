# 亿轨星途后端

Spring Boot 4.1.0 / Java 21 backend baseline. This repository is separate from the existing frontend source and owns its own Git history.

## Local prerequisites

- JDK 21
- Maven 3.9+
- Docker Desktop with the Linux container engine running for Compose services

## Build and test

```powershell
mvn clean verify
```

The `test` profile uses H2 only for an application-context smoke test. Runtime and integration data use MySQL; H2 is not the production database.

## Local application

```powershell
$env:SPRING_PROFILES_ACTIVE = 'local'
$env:DB_PASSWORD = 'your-local-mysql-password'
mvn spring-boot:run
```

Local Swagger UI is available at `/swagger-ui/index.html` when the local profile is active. Application business routes remain closed until the frontend OpenAPI contract is reviewed and implemented.

## Docker Compose

Copy `.env.example` to `.env`, replace the local placeholders, build the frontend into `../yiguixingtu-frontend/dist`, then run:

```powershell
docker compose up --build
```

The local Nginx entry is `http://localhost:8088`. Compose binds the sibling frontend build output; deploy environments must provide the frontend `dist` directory or adapt the image/build context. Never commit `.env`.

## Development log

See [`docs/dev-log.md`](docs/dev-log.md). Business APIs and schema migrations will be added only after the shared OpenAPI contract is frozen.
