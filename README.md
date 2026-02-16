# WarrantyWise – Product Warranty and Repair Management System

WarrantyWise is a production-structured Java 17 & Spring Boot 3 REST backend for managing product catalogs, customer product registrations, automatic warranty calculations, warranty repair claims, service center assignments, repair lifecycle updates, notifications, and immutable claim audit histories.

---

## Table of Contents

- [Project Overview](#project-overview)
- [Core Features](#core-features)
- [Technology Stack](#technology-stack)
- [Architecture](#architecture)
- [Project Folder Structure](#project-folder-structure)
- [Database Design & ER Diagram](#database-design--er-diagram)
- [Complete Business Workflow](#complete-business-workflow)
- [Authentication & Authorization (RBAC)](#authentication--authorization-rbac)
- [REST API Endpoints](#rest-api-endpoints)
- [Sample API Requests](#sample-api-requests)
- [Local Setup Instructions (Maven + PostgreSQL)](#local-setup-instructions-maven--postgresql)
- [Docker Setup Instructions](#docker-setup-instructions)
- [Running Tests](#running-tests)
- [Swagger / OpenAPI Documentation](#swagger--openapi-documentation)
- [Development Admin Credentials](#development-admin-credentials)

---

## Project Overview

In traditional post-purchase support systems, customers struggle to track warranty expiry dates and repair progress while administrators lack an auditable workflow across service centers. WarrantyWise solves this with:

- Automated warranty start and expiry calculation from purchase date and configured product warranty duration.
- Strict enforcement of serial-number uniqueness, product ownership, warranty eligibility, and single active claim per registration.
- Finite-state lifecycle enforcement (`SUBMITTED -> APPROVED / REJECTED -> ASSIGNED -> IN_REPAIR -> REPAIRED -> CLOSED`) backed by Flyway-managed PostgreSQL constraints and an immutable `claim_history` audit trail.

---

## Core Features

- **JWT Authentication & RBAC**: Stateless Bearer JWT authentication with BCrypt password hashing and three roles (`ADMIN`, `CUSTOMER`, `SERVICE_CENTER`).
- **Product Catalog Management**: Admin endpoints to create, update, activate, and deactivate products with configurable warranty duration in months.
- **Product Registration & Warranty Check**: Customers register products using unique serial numbers and purchase dates; WarrantyWise blocks future purchase dates and automatically computes warranty expiry and remaining days.
- **Warranty Claim Management**: Customers submit repair claims for active, in-warranty registered products; duplicate open claims are prevented; admins approve or reject claims with mandatory rejection reasons.
- **Service Center & Repair Execution**: Admins create service center accounts and assign approved claims; service centers update only their own assigned repairs across `IN_REPAIR`, `REPAIRED`, and `CLOSED`.
- **Audit Trail & Notifications**: Every claim status transition is recorded in `claim_history` with actor identity, role, remarks, and timestamp, and triggers user notifications.

---

## Technology Stack

| Layer / Tool | Technology |
| :--- | :--- |
| Language | Java 17 |
| Framework | Spring Boot 3.3.5 (Spring Web MVC, Spring Security, Spring Data JPA) |
| ORM | Hibernate (with `ddl-auto: validate`) |
| Database & Migrations | PostgreSQL 16 + Flyway |
| Authentication | JJWT 0.12.6 (HMAC-SHA256 JWT) + BCrypt |
| API Documentation | Springdoc OpenAPI 3 / Swagger UI (`2.6.0`) |
| Build Tool | Maven |
| Testing | JUnit 5, Mockito, Spring Boot Test (`MockMvc`), H2 (PostgreSQL mode) |
| Containerization | Docker & Docker Compose |

---

## Architecture

WarrantyWise follows a clean, feature-modular layered architecture inside `com.warrantywise`:

1. **Controller Layer**: Exposes REST endpoints, validates request DTOs (`@Valid`), and wraps responses in `ApiResponse<T>` or `PagedResponse<T>`.
2. **Service Layer**: Encapsulates all business rules, ownership enforcement, state-machine validation, and transactional boundaries.
3. **Repository Layer**: Spring Data JPA repositories with `@EntityGraph` fetch plans so `spring.jpa.open-in-view=false` works safely without N+1 or lazy initialization errors.
4. **Entity & Migration Layer**: JPA entities mapped strictly to Flyway-migrated PostgreSQL tables (`V1__init_schema.sql`, `V2__align_claim_and_repair_statuses.sql`).
5. **Mapper & DTO Layer**: Dedicated request/response Java `record` DTOs and mapper components—database entities are never exposed directly from controllers.
6. **Security & Exception Layer**: Stateless `JwtAuthenticationFilter`, `SecurityConfig`, `JwtAuthenticationEntryPoint` (401), `JwtAccessDeniedHandler` (403), and `@RestControllerAdvice` (`GlobalExceptionHandler`) for consistent error payloads.

---

## Project Folder Structure

```text
warrantywise-product-warranty-management/
├── Dockerfile
├── docker-compose.yml
├── .dockerignore
├── .env.example
├── pom.xml
├── README.md
└── src/
    ├── main/
    │   ├── java/com/warrantywise/
    │   │   ├── WarrantyWiseApplication.java
    │   │   ├── claim/               # WarrantyClaim, ClaimHistory, ClaimStatus, services, controllers, DTOs
    │   │   ├── common/              # ApiResponse, PagedResponse, OpenApiConfig, AppConfig, GlobalExceptionHandler
    │   │   ├── customer/            # Customer entity, profile service, controller, DTOs
    │   │   ├── notification/        # Notification entity, service, controller, DTOs
    │   │   ├── product/             # Product catalog entity, admin/public controllers, service, DTOs
    │   │   ├── registration/        # ProductRegistration, WarrantyCalculator, controllers, DTOs
    │   │   ├── repair/              # ServiceCenter, RepairAssignment, RepairStatus, controllers, DTOs
    │   │   └── security/            # JWT provider/filter, SecurityConfig, AuthController, BootstrapAdminInitializer
    │   └── resources/
    │       ├── application.yml
    │       ├── application-docker.yml
    │       └── db/migration/
    │           ├── V1__init_schema.sql
    │           └── V2__align_claim_and_repair_statuses.sql
    └── test/
        ├── java/com/warrantywise/
        │   ├── WarrantyWiseWorkflowIntegrationTest.java
        │   ├── claim/WarrantyClaimServiceTest.java
        │   ├── product/ProductServiceTest.java
        │   ├── registration/ProductRegistrationServiceTest.java
        │   ├── repair/RepairAssignmentServiceTest.java
        │   └── security/AuthServiceTest.java
        └── resources/
            └── application-test.yml
```

---

## Database Design & ER Diagram

All tables are created and evolved via Flyway migrations (`V1__init_schema.sql`, `V2__align_claim_and_repair_statuses.sql`) with unique constraints, foreign keys, check constraints, and indexes.

```mermaid
erDiagram
    USER_ACCOUNTS ||--o| CUSTOMERS : "links to"
    USER_ACCOUNTS ||--o| SERVICE_CENTERS : "links to"
    USER_ACCOUNTS ||--o{ NOTIFICATIONS : "receives"
    CUSTOMERS ||--o{ PRODUCT_REGISTRATIONS : "owns"
    PRODUCTS ||--o{ PRODUCT_REGISTRATIONS : "registered as"
    PRODUCT_REGISTRATIONS ||--o{ WARRANTY_CLAIMS : "covered by"
    CUSTOMERS ||--o{ WARRANTY_CLAIMS : "submits"
    WARRANTY_CLAIMS ||--o| REPAIR_ASSIGNMENTS : "assigned via"
    SERVICE_CENTERS ||--o{ REPAIR_ASSIGNMENTS : "executes"
    WARRANTY_CLAIMS ||--o{ CLAIM_HISTORY : "audited by"
    WARRANTY_CLAIMS ||--o{ NOTIFICATIONS : "triggers"
```

---

## Complete Business Workflow

1. **Admin Login & Product Setup**: Admin logs in and creates products with configured `warrantyDurationMonths`.
2. **Customer Onboarding**: Customer registers an account and receives a JWT token.
3. **Product Registration**: Customer registers a purchased product with a unique `serialNumber` and non-future `purchaseDate`.
4. **Automatic Warranty Calculation**: System sets `warrantyStartDate = purchaseDate` and `warrantyExpiryDate = purchaseDate.plusMonths(warrantyDurationMonths)`.
5. **Warranty Eligibility & Claim Submission**: Customer checks warranty status and submits a repair claim (`SUBMITTED`). System verifies customer ownership, active warranty coverage, and no existing open claim.
6. **Admin Claim Review**: Admin reviews and either approves (`APPROVED`) or rejects (`REJECTED`) the claim.
7. **Service Center Assignment**: Admin creates service centers and assigns an `APPROVED` claim (`ASSIGNED`).
8. **Repair Progress Updates**: Assigned service center updates repair progress sequentially: `ASSIGNED -> IN_REPAIR -> REPAIRED -> CLOSED`.
9. **Tracking & History**: Customer tracks live claim status, notifications, and the complete chronological `claim_history` timeline.

---

## Authentication & Authorization (RBAC)

All protected endpoints require an `Authorization: Bearer <jwt_token>` header.

| Role | Access Scope |
| :--- | :--- |
| `ADMIN` | Full management of products, service centers, all registrations/claims, claim approval/rejection, and repair assignment. |
| `CUSTOMER` | Manage own profile, register products, check warranty on own products, submit claims for own registrations, track own claims/history/notifications. |
| `SERVICE_CENTER` | View and update only repair assignments assigned to their own service center account (`IN_REPAIR`, `REPAIRED`, `CLOSED`). |

---

## REST API Endpoints

### Authentication
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Public | Register a customer account and return JWT |
| `POST` | `/api/auth/login` | Public | Authenticate any role (`ADMIN`, `CUSTOMER`, `SERVICE_CENTER`) |

### Products
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/products` | Authenticated | List active products (optional `?category=`) |
| `GET` | `/api/products/{productId}` | Authenticated | View product details |
| `POST` | `/api/admin/products` | `ADMIN` | Create product with warranty duration |
| `GET` | `/api/admin/products` | `ADMIN` | List all products (including inactive) |
| `PUT` | `/api/admin/products/{productId}` | `ADMIN` | Update product details & warranty duration |
| `PATCH` | `/api/admin/products/{productId}/activate` | `ADMIN` | Activate product |
| `PATCH` | `/api/admin/products/{productId}/deactivate` | `ADMIN` | Deactivate product |

### Customers, Registrations & Warranty Check
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/customers/me` | `CUSTOMER` | Get current customer profile |
| `PUT` | `/api/customers/me` | `CUSTOMER` | Update current customer profile |
| `POST` | `/api/registrations` | `CUSTOMER` | Register purchased product by serial number |
| `GET` | `/api/registrations` | `CUSTOMER`, `ADMIN` | List registrations (own for customer, all for admin) |
| `GET` | `/api/registrations/{registrationId}` | `CUSTOMER`, `ADMIN` | Get registration details |
| `GET` | `/api/warranty/check?serialNumber=...` | `CUSTOMER`, `ADMIN` | Check warranty status by serial number |
| `GET` | `/api/warranty/registrations/{registrationId}` | `CUSTOMER`, `ADMIN` | Check warranty status by registration ID |

### Warranty Claims & History
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/claims` | `CUSTOMER` | Submit a new warranty claim |
| `GET` | `/api/claims` | `CUSTOMER`, `ADMIN` | List claims (optional `?status=`) |
| `GET` | `/api/claims/{claimId}` | `CUSTOMER`, `ADMIN`, `SERVICE_CENTER` | View claim details and history (scoped by role/ownership) |
| `GET` | `/api/claims/{claimId}/history` | `CUSTOMER`, `ADMIN`, `SERVICE_CENTER` | View chronological status history |
| `GET` | `/api/admin/claims` | `ADMIN` | List all claims (optional `?status=`) |
| `POST` | `/api/admin/claims/{claimId}/approve` | `ADMIN` | Approve a `SUBMITTED` claim |
| `POST` | `/api/admin/claims/{claimId}/reject` | `ADMIN` | Reject a `SUBMITTED` claim |

### Service Centers & Repairs
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/admin/service-centers` | `ADMIN` | Create a service center and its login account |
| `GET` | `/api/admin/service-centers` | `ADMIN` | List service centers |
| `PATCH` | `/api/admin/service-centers/{serviceCenterId}/activate` | `ADMIN` | Activate service center and login |
| `PATCH` | `/api/admin/service-centers/{serviceCenterId}/deactivate` | `ADMIN` | Deactivate service center and login |
| `POST` | `/api/admin/claims/{claimId}/assign` | `ADMIN` | Assign an `APPROVED` claim to a service center |
| `GET` | `/api/service-center/repairs` | `SERVICE_CENTER` | List repairs assigned to authenticated service center |
| `GET` | `/api/service-center/repairs/{assignmentId}` | `SERVICE_CENTER` | View an assigned repair |
| `PATCH` | `/api/service-center/repairs/{assignmentId}/status` | `SERVICE_CENTER` | Update status (`IN_REPAIR`, `REPAIRED`, `CLOSED`) |

### Notifications
| Method | Endpoint | Access | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/notifications` | Authenticated | List current user's notifications |
| `PATCH` | `/api/notifications/{notificationId}/read` | Authenticated | Mark notification as read |

---

## Sample API Requests

### 1. Admin Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "admin@warrantywise.com",
    "password": "Admin@12345"
  }'
```

### 2. Create Product (Admin)
```bash
curl -X POST http://localhost:8080/api/admin/products \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -H "Content-Type: application/json" \
  -d '{
    "sku": "WW-LAP-1001",
    "name": "ProBook Ultra 15",
    "category": "Laptops",
    "brand": "ApexTech",
    "description": "15-inch OLED laptop",
    "warrantyDurationMonths": 24
  }'
```

### 3. Register Customer & Product
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "fullName": "Aarav Sharma",
    "email": "aarav@example.com",
    "password": "Password@123",
    "phone": "+91-9876543210",
    "address": "Bengaluru"
  }'

curl -X POST http://localhost:8080/api/registrations \
  -H "Authorization: Bearer <CUSTOMER_JWT>" \
  -H "Content-Type: application/json" \
  -d '{
    "productId": "<PRODUCT_UUID>",
    "serialNumber": "SN-APX-2026-0001",
    "purchaseDate": "2026-01-15",
    "invoiceNumber": "INV-2026-8841"
  }'
```

### 4. Submit Claim, Approve, Assign, Update Repair
```bash
# Customer submits claim
curl -X POST http://localhost:8080/api/claims \
  -H "Authorization: Bearer <CUSTOMER_JWT>" \
  -H "Content-Type: application/json" \
  -d '{
    "registrationId": "<REGISTRATION_UUID>",
    "issueDescription": "Display backlight flickers after 20 minutes of use"
  }'

# Admin approves claim
curl -X POST http://localhost:8080/api/admin/claims/<CLAIM_UUID>/approve \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"remarks": "Verified under active warranty"}'

# Admin assigns claim to service center
curl -X POST http://localhost:8080/api/admin/claims/<CLAIM_UUID>/assign \
  -H "Authorization: Bearer <ADMIN_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"serviceCenterId": "<SERVICE_CENTER_UUID>", "remarks": "Inspect display panel"}'

# Service center updates status (IN_REPAIR -> REPAIRED -> CLOSED)
curl -X PATCH http://localhost:8080/api/service-center/repairs/<ASSIGNMENT_UUID>/status \
  -H "Authorization: Bearer <SERVICE_CENTER_JWT>" \
  -H "Content-Type: application/json" \
  -d '{"status": "IN_REPAIR", "remarks": "Replacement panel ordered"}'
```

---

## Local Setup Instructions (Maven + PostgreSQL)

1. **Prerequisites**: Java 17+, Maven 3.9+, PostgreSQL 15/16.
2. **Create Database**:
   ```sql
   CREATE USER warrantywise WITH PASSWORD 'warrantywise';
   CREATE DATABASE warrantywise OWNER warrantywise;
   ```
3. **Configure Environment Variables** (copy `.env.example` to `.env` or export variables in your shell):
   ```bash
   DB_HOST=localhost
   DB_PORT=5432
   DB_NAME=warrantywise
   DB_USERNAME=warrantywise
   DB_PASSWORD=warrantywise
   JWT_SECRET=ChangeThisToAStrongRandomSecretKeyAtLeast32Chars!
   ```
4. **Build and Run**:
   ```bash
   mvn clean package
   mvn spring-boot:run
   ```
   Flyway automatically applies `V1__init_schema.sql` and `V2__align_claim_and_repair_statuses.sql` on startup.

---

## Docker Setup Instructions

Run both PostgreSQL 16 and the WarrantyWise API container together:

```bash
cp .env.example .env
docker compose up --build -d
```

Check container health and logs:
```bash
docker compose ps
docker compose logs -f app
```

Stop containers:
```bash
docker compose down
```

---

## Running Tests

Tests run with JUnit 5, Mockito, and Spring Boot Test against H2 configured in PostgreSQL compatibility mode with Flyway enabled (`src/test/resources/application-test.yml`):

```bash
mvn test
```

---

## Swagger / OpenAPI Documentation

Once the application is running:

- **Swagger UI**: `http://localhost:8080/swagger-ui.html`
- **OpenAPI JSON**: `http://localhost:8080/v3/api-docs`
- **Health Check**: `http://localhost:8080/actuator/health`

Click **Authorize** in Swagger UI and paste your JWT token (`Bearer <token>`) to test protected endpoints directly.

---

## Development Admin Credentials

For local and Docker development, `BootstrapAdminInitializer` seeds a default administrator account when `BOOTSTRAP_ADMIN_ENABLED=true`:

- **Email**: `admin@warrantywise.com`
- **Password**: `Admin@12345`

To change or disable these credentials, override `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_PASSWORD`, and `BOOTSTRAP_ADMIN_ENABLED=false` via environment variables before deployment.
