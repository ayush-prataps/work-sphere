# WorkSphere

Multi-tenant enterprise workflow and approval management backend built with **Java 21**, **Spring Boot 3**, **Spring Security (JWT + RBAC)**, **PostgreSQL**, **gRPC + Protocol Buffers**, and **JUnit 5 / Mockito**.

## Architecture

```mermaid
flowchart LR
    Client["Client / Swagger UI / Postman"] -->|"HTTP + Bearer JWT (:8080)"| WF["Workflow Service<br/>(Spring Boot)"]
    WF -->|"JPA / Hibernate"| PG_WF[("PostgreSQL<br/>worksphere_workflow")]
    WF -->|"gRPC + Protobuf (:9090)"| NS["Notification Service<br/>(Spring Boot)"]
    NS -->|"JPA / Hibernate"| PG_NS[("PostgreSQL<br/>worksphere_notification")]
```

### Services & Modules
- **`common-proto`** — Shared Protocol Buffers schema (`notification.proto`) and generated gRPC Java stubs (`SendNotification`, `GetNotifications`).
- **`workflow-service`** (`:8080`) — Main REST API handling organization onboarding, JWT authentication, RBAC (`ADMIN`, `MANAGER`, `EMPLOYEE`), tenant-isolated workflow lifecycle (`PENDING` → `APPROVED` / `REJECTED`), audit logging, OpenAPI/Swagger UI, and gRPC client integration.
- **`notification-service`** (`:9090` gRPC, `:8082` HTTP health) — Independent gRPC service that persists notification events in PostgreSQL and serves notification queries.

## Key Design Highlights
- **Organization-Level Tenant Isolation:** Every business entity (`users`, `workflow_requests`, `audit_logs`, `notifications`) is scoped by `organization_id`. The caller's `organizationId` is extracted exclusively from the verified JWT claims—never trusted from request payloads—and enforced across service and repository layers (`findByIdAndOrganizationId`, etc.).
- **Security & Validation:** Stateless JWT authentication, BCrypt password hashing, method-level `@PreAuthorize` RBAC, Jakarta Bean Validation (`@Valid`), and a centralized `@RestControllerAdvice` returning uniform JSON error payloads.
- **Audit Trail:** Records `ORGANIZATION_REGISTERED`, `USER_CREATED`, `USER_ROLE_UPDATED`, `REQUEST_CREATED`, `REQUEST_APPROVED`, and `REQUEST_REJECTED` events with actor ID, organization ID, entity ID, and timestamp.

## Tech Stack
- **Language / Framework:** Java 21, Spring Boot 3.4.5
- **Security:** Spring Security, JJWT (`0.12.6`), BCrypt
- **Persistence:** Spring Data JPA, Hibernate, PostgreSQL 17
- **Inter-Service RPC:** gRPC (`1.68.1`), Protocol Buffers (`3.25.5`)
- **Docs & Testing:** Springdoc OpenAPI / Swagger UI, JUnit 5, Mockito, MockMvc
- **Build & Runtime:** Maven, Docker, Docker Compose

## Quick Start (Docker Compose)

```zsh
docker compose up --build -d
```

- **Swagger UI:** http://localhost:8080/swagger-ui.html
- **Notification Service Health:** http://localhost:8082/health

To stop and remove containers:

```zsh
docker compose down
```

## Running Tests

```zsh
mvn test
```

## API Overview

| Method | Endpoint | Role | Description |
|---|---|---|---|
| `POST` | `/api/auth/register-organization` | Public | Register a new organization and initial `ADMIN` |
| `POST` | `/api/auth/login` | Public | Authenticate and receive a JWT access token |
| `GET` | `/api/organizations/current` | Authenticated | View current organization details |
| `POST` | `/api/users` | `ADMIN` | Create a user inside the admin's organization |
| `GET` | `/api/users` | `ADMIN` | List all users in the admin's organization |
| `GET` | `/api/users/managers` | Authenticated | List managers in the caller's organization |
| `PATCH` | `/api/users/{id}/role` | `ADMIN` | Update a user's role within the organization |
| `POST` | `/api/requests` | Authenticated | Submit a workflow request assigned to a manager |
| `GET` | `/api/requests` | Authenticated | List requests scoped by role & organization |
| `GET` | `/api/requests/{id}` | Authenticated | View a specific request (tenant & role checked) |
| `PATCH` | `/api/requests/{id}/decision` | `MANAGER` | Approve or reject an assigned `PENDING` request |
| `GET` | `/api/audit-logs` | `ADMIN` | View organization audit logs |
| `GET` | `/api/notifications` | Authenticated | Retrieve user notifications via gRPC |
