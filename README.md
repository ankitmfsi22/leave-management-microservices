# Leave Management Microservices

The Employee Leave & Approval Management System rebuilt as microservices with **Java 21, Spring Boot 4.2, Spring Cloud 2026.0 (Config, Eureka, Gateway, LoadBalancer, Circuit Breaker), MySQL, JWT and Docker**. It is multi-tenant: one deployment serves many companies and their data never mixes.

## Architecture

```
                         ┌──────────────────┐
 Client ──────────────▶  │ API Gateway :8080 │  JWT check, routing, X-Correlation-Id
                         └────────┬─────────┘
                    lb://employee-service   lb://leave-service
                 ┌────────────────┘               └──────────────┐
        ┌────────▼─────────┐   WebClient + Resilience4j  ┌────────▼────────┐
        │ employee-service │ ◀────────────────────────── │  leave-service  │
        │      :8081       │   /internal/employees/{id}  │      :8082      │
        └────────┬─────────┘                             └───┬─────────┬───┘
                 │ employee_db                       leave_db │         │ SMTP
            ┌────▼──────────────── MySQL 8.4 ─────────────────▼┐   ┌────▼────┐
            └──────────────────────────────────────────────────┘   │ Mailpit │
                                                                   └─────────┘
   Config Server :8888 (config-repo)  ◀── every service reads its config at startup
   Eureka :8761                       ◀── every service registers, callers discover by name
```

| Module | Port | Responsibility |
|---|---|---|
| `config-server` | 8888 | Serves configuration from `config-repo` (native profile; a Git URL in production) |
| `discovery-server` | 8761 | Eureka service registry |
| `api-gateway` | 8080 | Single entry point, validates JWT, routes through Eureka, adds a correlation id |
| `employee-service` | 8081 | Login and JWT issuing, employees, departments, internal employee lookup |
| `leave-service` | 8082 | Leave requests, approvals, balances, email notifications |
| MySQL | 3307 (host) | One server, schemas `employee_db` and `leave_db`, one user per service |
| Mailpit | 1025 / 8025 | Local SMTP server and web inbox |

Startup order: Config Server → Eureka → MySQL → services → Gateway.

## Key design decisions

| Topic | Decision |
|---|---|
| Database per service | Each service owns its schema and has a DB user that can only reach that schema. leave-service never reads `employee_db`; it asks employee-service over HTTP. |
| Service calls | `@LoadBalanced WebClient` resolves `http://employee-service` through Eureka and spreads calls across instances. The caller's JWT and correlation id are forwarded. |
| Resilience | Spring Cloud Circuit Breaker (Resilience4j): circuit breaker and time limiter per call, request timeout of 2 s, 2 retries with backoff for connection errors and 5xx only. A 404 is not retried and does not open the circuit. When employee-service is down the API returns **503**. |
| Data copied into leaves | Employee name, email and manager are copied into the leave request when it is applied, so lists and detail pages need no remote call. Approve/reject still fetch the applicant's current manager before deciding. |
| Leave balances | Created lazily by leave-service the first time they are needed, so creating an employee does not depend on leave-service (no distributed transaction). |
| Security | employee-service issues HS256 tokens with `sub`, `role`, `roles`, `email` and `tenant` claims. The gateway rejects missing/invalid tokens; each service validates the token again and applies `@PreAuthorize` on every endpoint plus ownership checks (defense in depth). `/internal/**` is not routed by the gateway. |
| Correlation id | Created by the gateway (or by a service when called directly), put in the MDC, written in every log line, returned in the response header and in every error body. Copied into async email threads. |
| Configuration | Shared settings in `config-repo/application.yml`, per service in `<service>.yml`, per profile in `<service>-<profile>.yml`. Secrets only come from environment variables. |

## Multi-tenancy

Shared schema with a `tenant_id` column on every table.

- `BaseEntity` has a Hibernate `@TenantId` field: Hibernate fills it on insert and adds `tenant_id = ?` to every query, including Specifications and JPQL. Service code never handles the tenant.
- The tenant comes from the `X-Tenant-Id` header **only at login**. After login it comes from the signed `tenant` claim in the JWT. A token for one tenant with a header for another tenant is rejected.
- Allowed tenants are configured in `app.tenancy.tenants` (`mindfire,acme`). Unknown tenants get 400.
- Unique keys and indexes start with `tenant_id`, so `admin@leave.dev` can exist in two tenants and every query uses an index.
- The dev seeder creates the same sample users in each tenant, one transaction per tenant.

## Project structure (per service)

```
com.mindfire.leavemanagement.<service>
├── controller      REST endpoints with @PreAuthorize
├── service         Interfaces
│   ├── impl        Business logic and transactions
│   └── specification  JPA Specifications for search filters
├── repository      Spring Data JPA repositories and JPQL
├── entity          JPA entities and domain rules
├── enums           Role, status and type enums
├── dto             request / response records
├── mapper          Entity <-> DTO mapping
├── client          (leave-service) employee-service client
├── security        JWT, SecurityConfig, AccessRules, current user, access policies
├── tenant          TenantContext, TenantFilter, Hibernate tenant resolver
├── filter          Correlation id filter
├── exception       Custom exceptions and GlobalExceptionHandler
├── notification    (leave-service) decision event, async listener, email
├── aspect          (leave-service) audit log and execution time
├── constant        Header names, validation patterns
└── config          Properties, OpenAPI, clock, async, seeder
```

## Running locally

Requirements: Java 21 and Docker. Copy `.env.example` to `.env` and set the passwords and a JWT secret (`openssl rand -base64 48`).

### Option 1: everything in Docker

```bash
docker compose --profile apps up -d --build
docker compose ps
```

### Option 2: infrastructure in Docker, services from the IDE or terminal

```bash
docker compose up -d                      # MySQL + Mailpit only
set -a; source .env; set +a
./mvnw -q clean install -DskipTests
./mvnw -pl config-server spring-boot:run      # terminal 1
./mvnw -pl discovery-server spring-boot:run   # terminal 2
./mvnw -pl employee-service spring-boot:run   # terminal 3
./mvnw -pl leave-service spring-boot:run      # terminal 4
./mvnw -pl api-gateway spring-boot:run        # terminal 5
```

| URL | What |
|---|---|
| http://localhost:8080 | API Gateway (use this for all API calls) |
| http://localhost:8761 | Eureka dashboard |
| http://localhost:8081/swagger-ui.html | employee-service Swagger |
| http://localhost:8082/swagger-ui.html | leave-service Swagger |
| http://localhost:8025 | Mailpit inbox |

Seed users in every tenant (dev profile), password `Welcome@123`: `admin@leave.dev` (ADMIN), `manager@leave.dev` (MANAGER, Priya Sharma), `rahul@leave.dev` and `neha@leave.dev` (EMPLOYEE, report to Priya).

## End-to-end flow through the gateway

```bash
GW=http://localhost:8080/api/v1
login() { curl -s -X POST $GW/auth/login -H "Content-Type: application/json" -H "X-Tenant-Id: $1" \
  -d "{\"email\":\"$2\",\"password\":\"Welcome@123\"}" | sed -E 's/.*"accessToken":"([^"]+)".*/\1/'; }

RAHUL=$(login mindfire rahul@leave.dev)
MANAGER=$(login mindfire manager@leave.dev)

curl -s -H "Authorization: Bearer $RAHUL" $GW/leave-balances/me
curl -s -X POST $GW/leaves -H "Authorization: Bearer $RAHUL" -H "Content-Type: application/json" \
  -d '{"leaveType":"CASUAL","startDate":"2027-01-11","endDate":"2027-01-13","reason":"Family function"}'
curl -s -H "Authorization: Bearer $MANAGER" "$GW/leaves/team?status=PENDING"
curl -s -X PATCH $GW/leaves/1/approve -H "Authorization: Bearer $MANAGER" \
  -H "Content-Type: application/json" -d '{"comment":"Enjoy"}'
```

The approval updates the leave and the balance in one transaction and an email appears in Mailpit after commit.

Resilience check: stop employee-service and approve another leave. The response is `503 Employee service is not available` instead of a hang or a 500.

## API overview (through the gateway)

| Method | Endpoint | Access |
|---|---|---|
| POST | `/auth/login` (header `X-Tenant-Id`) | Public |
| GET | `/employees/me` | Authenticated |
| GET | `/employees?departmentId=&managerId=&role=&status=&search=` | ADMIN (all), MANAGER (own team) |
| GET / POST / PUT / DELETE | `/employees/{id}` | Self/manager/ADMIN to read, ADMIN to change |
| GET / POST / PUT / DELETE | `/departments`, `/departments/{id}` | Authenticated to read, ADMIN to change |
| POST | `/leaves` | Authenticated |
| GET | `/leaves/me`, `/leaves/{id}` | Owner, manager, ADMIN |
| GET | `/leaves/team` | MANAGER |
| GET | `/leaves` | ADMIN |
| PATCH | `/leaves/{id}/approve`, `/leaves/{id}/reject` | Employee's MANAGER or ADMIN, never own leave |
| PATCH | `/leaves/{id}/cancel` | Owner, pending only |
| GET | `/leave-balances/me`, `/leave-balances/employees/{id}` | Self, manager, ADMIN |

Error body (all services):

```json
{
  "timestamp": "2026-12-27T10:15:30Z",
  "status": 503,
  "error": "Service Unavailable",
  "message": "Employee service is not available, please try again later",
  "path": "/api/v1/leaves/3/approve",
  "correlationId": "5f0c8c7e-..."
}
```

## Business rules

- Leave days are working days (weekends skipped). Past dates, end before start and requests across two years are rejected.
- A request cannot overlap a pending or approved one.
- Available balance = allocated − used − pending days. Yearly quota: CASUAL 12, SICK 10, EARNED 15.
- Approval locks the balance row (`SELECT ... FOR UPDATE`) and deducts the days in the same transaction. Every entity has `@Version` for optimistic locking.
- Rejection needs a comment. Only pending requests can be approved, rejected or cancelled.
- Deleting an employee is a soft delete; inactive employees cannot log in or review leaves.

## Tests and code quality

```bash
./mvnw clean verify
```

- Unit tests with JUnit 5 + Mockito (`@Mock` / `@InjectMocks`) for every service implementation.
- `EmployeeClientImplTest` runs the real WebClient against **MockWebServer**: token and correlation id forwarding, 404 without retry, 5xx retried and reported as unavailable.
- Spotless (Palantir Java Format) and Checkstyle run in the build; a git pre-commit hook blocks commits that fail them. One-time setup: `git config core.hooksPath .githooks`. Fix formatting with `./mvnw spotless:apply`.

## Docker

- One multi-stage `Dockerfile` for all modules (`--build-arg MODULE=<module>`), layered jar, non-root user, shared Maven cache between builds.
- `docker compose up -d` starts only MySQL and Mailpit for local development; `--profile apps` adds all five Spring services with health checks and startup ordering.
