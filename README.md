# Expense Split & Settle

A Java and Spring Boot REST API for sharing group expenses and settling balances. The project uses PostgreSQL for persistence, Flyway for database migrations, Spring Data JPA for persistence, and Spring Security with JWT bearer tokens.

> **Project status:** User registration/login and group membership APIs are implemented. The database schema includes expenses, splits, settlements, reversals, and a balance view, but the expense-splitting and settlement APIs are still planned work.

## Contents

- [Features](#features)
- [Technology](#technology)
- [Prerequisites](#prerequisites)
- [Local setup](#local-setup)
- [Run and test](#run-and-test)
- [API](#api)
- [Database](#database)
- [Security notes](#security-notes)
- [Project layout](#project-layout)
- [Roadmap](#roadmap)
- [Design documents](#design-documents)

## Features

### Implemented

- Account registration with BCrypt password hashing.
- Login with case-insensitive email lookup.
- 15-minute HS256 JWT access tokens.
- Stateless Spring Security bearer-token validation.
- Create groups with one supported ISO currency per group.
- List groups for the signed-in user and view group members.
- Add registered users to a group, remove members, and leave a group.
- Preserve departed members as inactive memberships so historical balances remain traceable.
- Flyway-managed PostgreSQL schema and a view for deriving member net balances.

### Planned

- Expense creation with equal, exact-amount, and percentage splits.
- Transactional balance recalculation and group balance endpoints.
- Settlement recording, reversal workflows, and suggested payments using debt simplification.

## Technology

| Component | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.5.6, Spring MVC |
| Authentication | Spring Security, JWT (HS256) |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL |
| Migrations | Flyway |
| Build | Maven Wrapper |

## Prerequisites

- JDK 17.
- PostgreSQL running locally or a PostgreSQL connection you can access.
- VS Code with the Extension Pack for Java is recommended; STS/Eclipse is not required.

The Maven Wrapper downloads the configured Maven distribution, so a separate Maven installation is not needed. On Windows, the wrapper needs `JAVA_HOME` set to the JDK installation.

## Local setup

### 1. Create the database

Create a database named `expense_split` in pgAdmin, or connect to PostgreSQL and run:

```sql
CREATE DATABASE expense_split;
```

### 2. Configure local settings

Copy the example file only if you do not already have a local `.env`:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Set the following values in `.env`:

```properties
DB_URL=jdbc:postgresql://localhost:5432/expense_split
DB_USERNAME=postgres
DB_PASSWORD=your_local_postgres_password
JWT_SECRET=your_base64_encoded_secret
```

Generate a Base64 JWT secret from 32 cryptographically random bytes in PowerShell:

```powershell
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
    $rng.GetBytes($bytes)
    [Convert]::ToBase64String($bytes)
} finally {
    $rng.Dispose()
}
```

Paste the generated value into `JWT_SECRET` in `.env`. The application rejects missing, invalid Base64, or shorter-than-32-byte signing keys. `.env` is excluded from Git; never commit database passwords or signing keys.

Spring Boot loads `.env` automatically from the project root. Flyway applies the database migrations on startup, and Hibernate validates entity mappings against the migrated schema.

## Run and test

From the project root in a VS Code PowerShell terminal:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\mvnw.cmd test
```

Start the application:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
.\mvnw.cmd spring-boot:run
```

The API listens at `http://localhost:8080`. Stop it with **Ctrl+C**.

The current unit test suite covers authentication, JWT issuance, and model identifiers. PostgreSQL-backed endpoint checks have also been run locally; temporary test accounts and groups were removed afterward.

## API

All endpoints use the `/api/v1` prefix and JSON request/response bodies.

### Authentication

| Method | Path | Access | Result |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Creates an account and returns a bearer token (`201 Created`) |
| `POST` | `/api/v1/auth/login` | Public | Authenticates and returns a bearer token (`200 OK`) |

Registration request:

```json
{
  "email": "alex@example.com",
  "password": "replace-with-a-12-plus-character-password",
  "displayName": "Alex"
}
```

Passwords must be at least 12 characters and no more than 72 UTF-8 bytes. Do not send passwords in URLs or log request bodies.

Login request:

```json
{
  "email": "alex@example.com",
  "password": "replace-with-your-password"
}
```

Successful registration and login return:

```json
{
  "tokenType": "Bearer",
  "accessToken": "<JWT>",
  "expiresAt": "<UTC timestamp>",
  "user": {
    "id": "<user UUID>",
    "email": "alex@example.com",
    "displayName": "Alex"
  }
}
```

Use the access token on protected routes:

```http
Authorization: Bearer <JWT>
```

### Groups and membership

| Method | Path | Access | Result |
|---|---|---|---|
| `POST` | `/api/v1/groups` | Authenticated | Creates a group; creator becomes its first member (`201 Created`) |
| `GET` | `/api/v1/groups` | Authenticated | Lists the caller's active groups |
| `GET` | `/api/v1/groups/{groupId}` | Active group member | Returns group details and member history |
| `POST` | `/api/v1/groups/{groupId}/members` | Group creator | Adds or reactivates a registered member |
| `DELETE` | `/api/v1/groups/{groupId}/members/me` | Active member | Leaves the group (`204 No Content`) |
| `DELETE` | `/api/v1/groups/{groupId}/members/{userId}` | Group creator | Marks another member inactive (`204 No Content`) |

Create-group request:

```json
{
  "name": "Weekend trip",
  "currencyCode": "USD"
}
```

The currency code must identify a supported ISO 4217 currency. Currency conversion is not supported. To add a member, send an email address belonging to an already registered user:

```json
{
  "email": "sam@example.com"
}
```

The group creator manages membership. Other active members can leave themselves. The creator cannot leave until group ownership transfer is implemented. Inactive members retain their historical records but cannot access the group.

### Errors

Handled API errors use Spring `ProblemDetail` responses. Common status codes:

- `400 Bad Request` — invalid request or unsupported currency.
- `401 Unauthorized` — missing/invalid token or invalid login credentials.
- `403 Forbidden` — a non-creator attempts to manage membership.
- `404 Not Found` — group/member/user does not exist or the caller is not an active group member.
- `409 Conflict` — duplicate email, duplicate active membership, or creator attempts to leave/remove themselves.

## Database

Flyway migration `V1__create_expense_split_schema.sql` creates:

- `user_accounts`
- `expense_groups`
- `group_members`
- `expenses` and `expense_shares`
- `expense_reversals`
- `settlements` and `settlement_reversals`
- `group_member_balances` view

All IDs are UUIDs supplied by the application. Monetary columns use PostgreSQL `NUMERIC(19,4)` and Java `BigDecimal`. Each group uses one currency. The balance view derives net balances from expenses, shares, settlements, and reversals; positive values mean the member is owed money, negative values mean the member owes money.

Expense and settlement records are append-only. A full reversal offsets an original record without deleting it. Split-total validation and currency-specific rounding are service-layer responsibilities and will be implemented with the expense stage.

PostgreSQL 18.4 was used for local migration and application validation. Flyway may emit a warning that this database version is newer than its currently tested PostgreSQL range; the migration applied successfully in the local setup.

## Security notes

- Passwords are hashed with BCrypt; raw passwords are never persisted.
- JWTs expire after 15 minutes. There are no refresh-token or logout endpoints yet.
- Keep `DB_PASSWORD` and `JWT_SECRET` in `.env` locally and a secret manager in deployed environments.
- The `.env` file is Git-ignored; `.env.example` contains placeholders only.
- Current membership checks are enforced by group services. Expense-level authorization will be added with the expense API.

## Project layout

```text
src/main/java/com/example/expensesplit/
├── config/       # Spring and JWT configuration
├── controller/   # REST controllers
├── dto/          # Request and response records
├── entity/       # JPA entities and embedded IDs
├── enums/        # Domain enums
├── exception/    # Domain exceptions and API error responses
├── repository/   # Spring Data repositories
├── security/     # JWT token service
└── service/      # Business services

src/main/resources/
├── application.yml
└── db/migration/ # Flyway SQL migrations
```

## Roadmap

1. **Foundation:** Maven Wrapper, PostgreSQL, Flyway schema, and JPA model.
2. **Security and users:** registration, login, password hashing, and JWT validation. **Implemented.**
3. **Groups and membership:** group creation, membership lifecycle, and access rules. **Implemented.**
4. **Expenses and splits:** equal, exact-amount, and percentage-based splits.
5. **Balances and settlements:** derived balances, settlement records, and greedy debt simplification.
6. **Hardening:** concurrency tests, API documentation, and end-to-end coverage.

## Design documents

- [Project brief](docs/project-brief.md)
- [Product design](docs/design.md)
- [Backend architecture](docs/architecture.md)
- [Database schema notes](docs/database-schema.md)
- [Visual database schema](docs/database-schema.html)
- [Project structure and build stages](docs/project-structure.md)
