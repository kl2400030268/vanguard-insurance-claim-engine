# Vanguard Mutual Insurance

This repository contains six independently built Spring Boot services:

| Service | Port | Purpose |
|---|---:|---|
| `insurance-eureka-server` | 8761 | Service registry |
| `auth-service` | 8084 | Login and JWT generation |
| `insurance-service` | 8081 | Policy APIs and MySQL persistence |
| `claim-service` | 8082 | Claim intake and processing |
| `settlement-service` | 8083 | Settlement records |
| `insurance-api-gateway` | 8000 | Gateway routes and static frontend |

## Local configuration

The repository deliberately contains no database password, JWT signing key, or login password. Before running the services, set these environment variables in each service terminal (or configure them in your IDE's run configuration):

- `VANGUARD_JWT_SECRET`: use the same random value of at least 32 bytes for all services.
- `INSURANCE_DB_USERNAME` and `INSURANCE_DB_PASSWORD`: credentials for the existing MySQL `insurance_db` database.
- `VANGUARD_AUTH_USERNAME` and `VANGUARD_AUTH_PASSWORD`: local login credentials for the demo.

`.env.example` is a names-only template with placeholders. Spring Boot does not load that file automatically; set the variables in the process environment. Never replace the placeholders with real credentials in a committed file.

## Startup order

Start MySQL, then start the services in separate terminals in this order: Eureka, Auth, Insurance, Claim, Settlement, API Gateway. Open the Eureka dashboard at `http://localhost:8761/` and the frontend at `http://localhost:8000/`.

Each service folder has its own Maven project and `pom.xml`.
