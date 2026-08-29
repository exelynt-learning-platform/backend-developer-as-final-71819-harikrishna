# Resource Booking API

> **Exelynt Assignment — Implemented on branch: `exelynt-assignment`**

---

## Overview

A production-quality **RESTful Resource Booking System** built with Java 17 and Spring Boot 3.  
Users can view bookable resources and manage reservations. Administrators have full CRUD access to
resources and all reservations. Authentication is JWT-based with role-based access control (RBAC).

---

## Features

- **JWT Authentication** — stateless Bearer token login
- **Role-based Access Control (RBAC)** — `ADMIN` and `USER` roles
- **Resource Management** — full CRUD (ADMIN), read-only (USER)
- **Reservation Management** — create (USER/ADMIN), full CRUD (ADMIN)
- **Secure User Ownership** — reservation identity comes from JWT, never from request body
- **Reservation Filtering** — status, minPrice, maxPrice
- **Pagination** — configurable page/size
- **Sorting** — configurable sort field and direction
- **Booking Conflict Detection** — overlapping reservations rejected (409 Conflict)
- **Input Validation** — Jakarta Bean Validation on all request DTOs
- **Structured Error Responses** — consistent JSON error format, no stack traces exposed
- **Swagger / OpenAPI** — interactive API documentation with JWT authorization
- **Seed Data** — pre-loaded admin and user accounts with sample resources
- **Automated Tests** — 27+ integration tests using H2 in-memory database

---

## Technology Stack

| Technology         | Version        | Purpose                          |
|--------------------|----------------|----------------------------------|
| Java               | 17             | Language                         |
| Spring Boot        | 3.3.4          | Application framework            |
| Spring Security    | 6.x            | Authentication & authorization   |
| Spring Data JPA    | 3.x            | Database access (Hibernate ORM)  |
| Spring Validation  | 3.x            | Request validation               |
| MySQL              | 8.x            | Production database              |
| H2                 | (test only)    | In-memory test database          |
| JJWT               | 0.12.6         | JWT generation and validation    |
| Springdoc OpenAPI  | 2.6.0          | Swagger UI                       |
| Lombok             | Latest         | Boilerplate reduction            |
| Maven              | 3.x            | Build tool                       |

---

## Architecture

Clean layered architecture — controllers are thin, business logic lives in services.

```
src/main/java/com/exelynt/booking/
├── BookingApplication.java          # Entry point
├── config/
│   ├── SecurityConfig.java          # Spring Security filter chain
│   ├── OpenApiConfig.java           # Swagger / JWT scheme config
│   └── DataInitializer.java         # Seed users and resources
├── controller/
│   ├── AuthController.java          # POST /auth/login
│   ├── ResourceController.java      # CRUD /resources
│   └── ReservationController.java   # CRUD /reservations
├── dto/                             # Request/Response DTOs (no entity exposure)
├── entity/                          # JPA entities (User, Resource, Reservation)
├── repository/                      # Spring Data JPA repositories
├── service/                         # Business logic
│   ├── AuthService.java
│   ├── ResourceService.java
│   └── ReservationService.java
├── security/
│   ├── JwtService.java              # Token generation/validation
│   ├── JwtAuthenticationFilter.java # Bearer token extraction filter
│   └── CustomUserDetailsService.java
├── specification/
│   └── ReservationSpecification.java # Dynamic JPA filtering
├── exception/                        # Custom exceptions + GlobalExceptionHandler
└── util/
    └── SecurityUtil.java             # SecurityContext helper
```

---

## Database Schema

```
users                    resources               reservations
---------                ---------               ---------------
id (PK)                  id (PK)                 id (PK)
username (UNIQUE)        name                    resource_id (FK → resources)
password (BCrypt)        description             user_id (FK → users)
role (ADMIN/USER)        available (bool)        start_time
                                                 end_time
                                                 price (DECIMAL 10,2)
                                                 status (PENDING/CONFIRMED/CANCELLED)
                                                 created_at
```

> **Money:** `price` is stored as `DECIMAL(10,2)` and handled with `BigDecimal` in Java — never `double` or `float`.

---

## Prerequisites

- Java 17+
- Maven 3.6+
- MySQL 8.x

---

## Database Setup

```sql
CREATE DATABASE resource_booking CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Grant a user access and note the credentials for the environment variables below.

---

## Environment Variables

The application reads all sensitive configuration from environment variables.  
**Do NOT hardcode credentials in any file.**

| Variable      | Description                                  | Example                                        |
|---------------|----------------------------------------------|------------------------------------------------|
| `DB_URL`      | JDBC URL for MySQL                           | `jdbc:mysql://localhost:3306/resource_booking` |
| `DB_USERNAME` | MySQL username                               | `root`                                         |
| `DB_PASSWORD` | MySQL password                               | *(your password)*                              |
| `JWT_SECRET`  | Secret key for signing JWTs (min 256 bits)   | *(strong random string)*                       |

### Setting environment variables (Linux/macOS)

```bash
export DB_URL=jdbc:mysql://localhost:3306/resource_booking
export DB_USERNAME=root
export DB_PASSWORD=<your-password>
export JWT_SECRET=<strong-random-secret-at-least-32-chars>
```

### Setting environment variables (Windows PowerShell)

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/resource_booking"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<your-password>"
$env:JWT_SECRET = "<strong-random-secret-at-least-32-chars>"
```

---

## How to Run

### 1. Build

```bash
mvn clean install
```

### 2. Run

```bash
mvn spring-boot:run
```

Or with explicit environment variables:

```bash
DB_URL=jdbc:mysql://localhost:3306/resource_booking \
DB_USERNAME=root \
DB_PASSWORD=<pass> \
JWT_SECRET=<secret> \
mvn spring-boot:run
```

### 3. Run tests only (no MySQL needed — uses H2)

```bash
mvn test
```

### 4. Build JAR

```bash
mvn clean package
java -jar target/resource-booking-1.0.0.jar
```

---

## API Documentation

Swagger UI is available at:

```
http://localhost:8080/swagger-ui.html
```

OpenAPI JSON:

```
http://localhost:8080/api-docs
```

**How to authenticate in Swagger:**
1. Call `POST /auth/login` in Swagger with your credentials.
2. Copy the `token` value from the response.
3. Click the **Authorize** button (🔒) at the top.
4. Enter: `Bearer <your-token>`
5. Click **Authorize** — all subsequent requests will include the JWT.

---

## Authentication

```http
POST /auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "admin123"
}
```

**Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "type": "Bearer",
  "username": "admin",
  "role": "ADMIN"
}
```

Use the token in subsequent requests:
```
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

---

## Roles and Permissions

| Endpoint                    | ADMIN | USER          |
|-----------------------------|-------|---------------|
| `POST /auth/login`          | ✅    | ✅            |
| `GET /resources`            | ✅    | ✅            |
| `GET /resources/{id}`       | ✅    | ✅            |
| `POST /resources`           | ✅    | ❌ (403)      |
| `PUT /resources/{id}`       | ✅    | ❌ (403)      |
| `DELETE /resources/{id}`    | ✅    | ❌ (403)      |
| `POST /reservations`        | ✅    | ✅            |
| `GET /reservations`         | ✅ (all) | ✅ (own only) |
| `GET /reservations/{id}`    | ✅ (any) | ✅ (own only → 403 otherwise) |
| `PUT /reservations/{id}`    | ✅    | ❌ (403)      |
| `DELETE /reservations/{id}` | ✅    | ❌ (403)      |

---

## API Endpoints

### Authentication

| Method | Path         | Description              | Auth Required |
|--------|--------------|--------------------------|---------------|
| POST   | /auth/login  | Login, receive JWT token | No            |

### Resources

| Method | Path              | Description             | Roles       |
|--------|-------------------|-------------------------|-------------|
| GET    | /resources        | List all resources      | ADMIN, USER |
| GET    | /resources/{id}   | Get resource by ID      | ADMIN, USER |
| POST   | /resources        | Create new resource     | ADMIN only  |
| PUT    | /resources/{id}   | Update resource         | ADMIN only  |
| DELETE | /resources/{id}   | Delete resource         | ADMIN only  |

### Reservations

| Method | Path                 | Description                    | Roles       |
|--------|----------------------|--------------------------------|-------------|
| POST   | /reservations        | Create reservation             | ADMIN, USER |
| GET    | /reservations        | List reservations (filtered)   | ADMIN, USER |
| GET    | /reservations/{id}   | Get reservation by ID          | ADMIN, USER |
| PUT    | /reservations/{id}   | Update reservation status      | ADMIN only  |
| DELETE | /reservations/{id}   | Delete reservation             | ADMIN only  |

---

## Reservation Filtering

`GET /reservations` supports the following query parameters:

| Parameter   | Type    | Description                              | Default |
|-------------|---------|------------------------------------------|---------|
| `status`    | String  | `PENDING`, `CONFIRMED`, or `CANCELLED`   | (none)  |
| `minPrice`  | Decimal | Minimum price (inclusive)                | (none)  |
| `maxPrice`  | Decimal | Maximum price (inclusive)                | (none)  |
| `page`      | Integer | Page number (0-indexed)                  | 0       |
| `size`      | Integer | Results per page                         | 10      |
| `sort`      | String  | Sort field: `price`, `createdAt`, `startTime` | `createdAt` |
| `direction` | String  | `asc` or `desc`                          | `desc`  |

**Example:**
```
GET /reservations?status=CONFIRMED&minPrice=500&maxPrice=5000&page=0&size=10&sort=price&direction=desc
```

---

## Seed Users

> ⚠️ These are **development/test credentials only**. Change before any real deployment.

| Username | Password | Role  |
|----------|----------|-------|
| `admin`  | `admin123` | ADMIN |
| `user`   | `user123`  | USER  |

Passwords are stored using BCrypt — never plain text.

---

## Example API Requests

### Login as ADMIN
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"admin123"}'
```

### Login as USER
```bash
curl -X POST http://localhost:8080/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user","password":"user123"}'
```

### List Resources (USER)
```bash
curl http://localhost:8080/resources \
  -H "Authorization: Bearer <USER_TOKEN>"
```

### Create Resource (ADMIN)
```bash
curl -X POST http://localhost:8080/resources \
  -H "Authorization: Bearer <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Conference Room A","description":"Large meeting room","available":true}'
```

### Create Reservation (USER)
```bash
curl -X POST http://localhost:8080/reservations \
  -H "Authorization: Bearer <USER_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{
    "resourceId": 1,
    "startTime": "2026-09-01T10:00:00",
    "endTime": "2026-09-01T12:00:00",
    "price": 1500.50
  }'
```

> Note: There is **no `userId` field** in the request. The user identity is automatically taken from the JWT.

### List Own Reservations (USER)
```bash
curl "http://localhost:8080/reservations?page=0&size=10" \
  -H "Authorization: Bearer <USER_TOKEN>"
```

### List All Reservations with Filters (ADMIN)
```bash
curl "http://localhost:8080/reservations?status=PENDING&minPrice=500&maxPrice=5000&page=0&size=10&sort=price&direction=desc" \
  -H "Authorization: Bearer <ADMIN_TOKEN>"
```

### Update Reservation Status (ADMIN)
```bash
curl -X PUT http://localhost:8080/reservations/1 \
  -H "Authorization: Bearer <ADMIN_TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"status":"CONFIRMED"}'
```

---

## Pagination Response Format

```json
{
  "content": [
    {
      "id": 1,
      "resourceId": 1,
      "resourceName": "Conference Room A",
      "userId": 2,
      "username": "user",
      "startTime": "2026-09-01T10:00:00",
      "endTime": "2026-09-01T12:00:00",
      "price": 1500.50,
      "status": "PENDING",
      "createdAt": "2026-08-29T10:00:00"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

---

## Error Responses

| HTTP Code | Error              | When                                          |
|-----------|--------------------|-----------------------------------------------|
| 400       | Bad Request        | Validation failure, invalid dates, invalid input |
| 401       | Unauthorized       | Missing/invalid/expired JWT                   |
| 403       | Forbidden          | Authenticated but insufficient role or accessing another user's reservation |
| 404       | Not Found          | Resource or reservation doesn't exist         |
| 409       | Conflict           | Overlapping reservation for the same resource |
| 500       | Internal Error     | Unexpected server error (no details exposed)  |

**Error Response Format:**
```json
{
  "timestamp": "2026-08-29T10:00:00",
  "status": 400,
  "error": "Validation Failed",
  "message": "One or more fields failed validation",
  "fieldErrors": {
    "price": "Price must be greater than 0",
    "resourceId": "Resource ID is required"
  }
}
```

---

## Testing

### Run all tests (no MySQL required)

```bash
mvn test
```

Tests use an H2 in-memory database configured in `src/test/resources/application.properties`.

### Test coverage includes

| Category        | Tests                                                                    |
|-----------------|--------------------------------------------------------------------------|
| Authentication  | Successful ADMIN login, USER login, invalid credentials, invalid JWT     |
| Authorization   | USER GET resources, USER cannot POST/DELETE, ADMIN can POST/DELETE       |
| Reservations    | Create, JWT ownership, USER sees own only, ADMIN sees all                |
| Reservation CRUD| ADMIN update/delete, USER cannot update                                  |
| Filtering       | By status, minPrice, maxPrice, price range                               |
| Pagination      | Page and size parameters                                                 |
| Sorting         | Sort field and direction                                                 |
| Validation      | Invalid price, invalid date range, missing fields                        |
| Error handling  | 404 for missing resource, 401 for bad token, 403 for wrong role          |

---

## Security Notes

- **BCrypt password hashing** — all passwords stored with BCrypt, never plain text
- **JWT-based stateless authentication** — no server-side sessions
- **User ownership enforced server-side** — JWT identity used exclusively; no `userId` in reservation request
- **No hardcoded secrets** — all credentials loaded from environment variables
- **JWT expiration** — configured via `jwt.expiration.ms` (default: 86400000ms = 24 hours)
- **CSRF disabled** — appropriate for stateless REST API
- **Secrets never in source control** — `.gitignore` excludes `.env` files
- **No stack traces in API responses** — `GlobalExceptionHandler` returns safe error messages

---

## Git Usage

The implementation is on branch **`exelynt-assignment`**.  
The `main` branch is untouched.

```bash
git checkout exelynt-assignment
```

---

## JWT Configuration

| Property              | Description                            | Default  |
|-----------------------|----------------------------------------|----------|
| `JWT_SECRET`          | Secret key for HS256 signing (env var) | Required |
| `jwt.expiration.ms`   | Token validity in milliseconds         | 86400000 (24h) |
