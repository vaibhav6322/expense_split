# Expense Split & Settle

A Java and Spring Boot REST API for sharing group expenses and settling balances. The project uses Spring Data JPA for persistence, PostgreSQL, Flyway for database migrations, and Spring Security with JWT bearer tokens.

> **Project status:** Registration/login, group membership, expense splitting, balance queries, settlement recording, and full reversals are implemented. The APIs have been exercised against the local PostgreSQL database.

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
- Record expenses with equal, exact-amount, or percentage-based splits.
- Apply deterministic, currency-aware minor-unit rounding to equal and percentage splits.
- Derive balances from the PostgreSQL ledger view.
- Suggest settlement payments with a greedy max-heap debt simplification.
- Record settlements with overpayment checks and full-reversal support.
- Serialize ledger writes and membership changes per group using a PostgreSQL row lock.
- Flyway-managed PostgreSQL schema and a view for deriving member net balances.

### Still planned

- Ownership transfer and group deletion workflows.
- Refresh tokens and explicit logout/revocation.
- API documentation generation and broader automated PostgreSQL integration tests.

## Technology

| Component | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.5.6, Spring MVC |
| Authentication | Spring Security, JWT (HS256) |
| Persistence | Spring Data JPA / Hibernate |
| Boilerplate reduction | Lombok (`@Getter`, protected JPA no-arg constructors) |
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

The current unit test suite covers authentication, JWT issuance, model identifiers, and split calculation. PostgreSQL-backed checks have exercised the schema, group APIs, expense-to-balance-to-settlement flow, overpayment rejection, and reversals. Temporary verification data was removed afterward.

## Frontend

The React and TypeScript frontend lives in `frotend/`. Start PostgreSQL and the Spring Boot API first, then open a second terminal:

```powershell
Set-Location .\frotend
npm install
npm run dev
```

Open the Vite URL printed in the terminal (normally `http://localhost:5173`). Vite proxies `/api` requests to `http://localhost:8080`, so the frontend can use the existing API without changing backend CORS or security settings. For a production build, run `npm run build` from `frotend/`; the generated files are written to `frotend/dist/`.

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
| `POST` | `/api/v1/groups/{groupId}/expenses` | Active group member | Records an expense and its splits (`201 Created`) |
| `GET` | `/api/v1/groups/{groupId}/expenses` | Active group member | Lists expenses and their reversal status |
| `DELETE` | `/api/v1/groups/{groupId}/expenses/{expenseId}` | Active group member | Records a full reversal; original entry remains (`200 OK`) |
| `GET` | `/api/v1/groups/{groupId}/balances` | Active group member | Returns net balances for all historical members |
| `GET` | `/api/v1/groups/{groupId}/settlement-suggestions` | Active group member | Suggests transfers from current net balances |
| `POST` | `/api/v1/groups/{groupId}/settlements` | Active group member | Records a settlement (`201 Created`) |
| `GET` | `/api/v1/groups/{groupId}/settlements` | Active group member | Lists recorded settlements and reversal status |
| `DELETE` | `/api/v1/groups/{groupId}/settlements/{settlementId}` | Active group member | Records a full reversal; original entry remains (`200 OK`) |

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

### Expenses

Create an equal split:

```json
{
  "payerUserId": "<active group member UUID>",
  "description": "Groceries",
  "totalAmount": 24.00,
  "splitMethod": "EQUAL",
  "splits": [
    { "userId": "<first member UUID>" },
    { "userId": "<second member UUID>" },
    { "userId": "<third member UUID>" }
  ]
}
```

For `EXACT`, each split supplies an `amount` and omits `percentage`:

```json
{
  "payerUserId": "<member UUID>",
  "description": "Custom shares",
  "totalAmount": 24.00,
  "splitMethod": "EXACT",
  "splits": [
    { "userId": "<first member UUID>", "amount": 10.00 },
    { "userId": "<second member UUID>", "amount": 14.00 }
  ]
}
```

For `PERCENTAGE`, each split supplies a `percentage` and omits `amount`; percentages must total exactly 100. Amounts use the currency's ISO minor-unit scale. Equal-split leftover units go by participant UUID order; percentage-split leftover units go by largest fractional remainder, then UUID.

### Balances and settlements

The balances endpoint includes inactive historical members. Positive net balance means a member is owed money; negative means they owe. Settlement suggestions pair debtors with creditors using a greedy max-heap; they are suggestions, not completed payments, and the heuristic is not guaranteed to find the global minimum for every possible balance set.

Record a settlement using the payer, recipient, and amount from a current balance/suggestion:

```json
{
  "payingUserId": "<debtor UUID>",
  "receivingUserId": "<creditor UUID>",
  "amount": 8.00
}
```

Correct an expense or settlement with its `DELETE` route and a reason body, for example `{ "reason": "Entered twice" }`. This records a full reversal; it does not physically delete the original transaction. Record a corrected transaction separately.

### Errors

Handled API errors use Spring `ProblemDetail` responses. Common status codes:

- `400 Bad Request` — invalid request, malformed JSON, invalid UUID path value, or unsupported currency.
- `401 Unauthorized` — missing/invalid token or invalid login credentials.
- `403 Forbidden` — a non-creator attempts to manage membership.
- `404 Not Found` — group/member/user does not exist or the caller is not an active group member.
- `409 Conflict` — duplicate email, duplicate active membership, creator attempts to leave/remove themselves, record already reversed, or settlement exceeds current debtor/creditor balances.
- `405 Method Not Allowed` — HTTP method is not supported by the endpoint.
- `415 Unsupported Media Type` — request body is not sent as `application/json`.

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

Expense and settlement records are append-only. A full reversal offsets an original record without deleting it. Services validate split totals and currency-specific rounding before writing the ledger.

PostgreSQL 18.4 was used for local migration and application validation. Flyway may emit a warning that this database version is newer than its currently tested PostgreSQL range; the migration applied successfully in the local setup.

## Security notes

- Spring Security is stateless: registration and login are public; every other API requires a valid JWT bearer token.
- Protected controllers receive the verified token subject as a UUID through the shared `@CurrentUserId` annotation.
- Passwords are hashed with BCrypt; raw passwords are never persisted.
- JWTs expire after 15 minutes. There are no refresh-token or logout endpoints yet.
- Keep `DB_PASSWORD` and `JWT_SECRET` in `.env` locally and a secret manager in deployed environments.
- The `.env` file is Git-ignored; `.env.example` contains placeholders only.
- Group, expense, balance, and settlement operations require active membership. Membership changes and ledger writes lock the group row to serialize concurrent operations affecting one group's balances.

## Project layout

```text
src/main/java/com/example/expensesplit/
├── config/       # Spring and JWT configuration
├── controller/   # Auth, group, expense, balance, settlement REST controllers
├── dto/
│   ├── request/  # Validated API request records
│   └── response/ # API response records
├── entity/       # JPA entities and embedded IDs
├── enums/        # Domain enums
├── exception/    # Domain exceptions and API error responses
├── repository/   # Spring Data repositories
├── security/     # JWT token service and current-user principal binding
└── service/      # Auth, group, expense, balance and settlement use cases

src/main/resources/
├── application.yml
└── db/migration/ # Flyway SQL migrations
```

## Roadmap

1. **Foundation:** Maven Wrapper, PostgreSQL, Flyway schema, and JPA model.
2. **Security and users:** registration, login, password hashing, and JWT validation. **Implemented.**
3. **Groups and membership:** group creation, membership lifecycle, and access rules. **Implemented.**
4. **Expenses and splits:** equal, exact-amount, and percentage-based splits. **Implemented.**
5. **Balances and settlements:** derived balances, settlement recording/reversals, and greedy payment suggestions. **Implemented.**
6. **Hardening:** concurrency tests, API documentation, and end-to-end coverage.

## Design documents

- [Project brief](docs/project-brief.md)
- [Product design](docs/design.md)
- [Backend architecture](docs/architecture.md)
- [Database schema notes](docs/database-schema.md)
- [Visual database schema](docs/database-schema.html)
- [Project structure and build stages](docs/project-structure.md)
