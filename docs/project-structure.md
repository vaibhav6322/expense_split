# Project Structure and Build Stages

## Project conventions

- **Build:** Maven
- **Base package:** `com.example.expensesplit`
- **Java:** 17
- **Application style:** Spring MVC REST API. Controllers handle HTTP and JSON; this backend does not render server-side HTML views.
- **Layering:** controllers → services → repositories, with entities and DTOs kept separate.
- **Security:** Spring Security is included from the scaffold stage. JWT authentication and authorization are implemented in the security stage.

## Directory layout

```text
expense-split/
├── .gitignore
├── .env                              # Local database settings; ignored by Git
├── .env.example                      # Safe connection template
├── .mvn/
│   └── wrapper/
│       ├── maven-wrapper.jar
│       └── maven-wrapper.properties
├── mvnw
├── mvnw.cmd
├── pom.xml
├── frotend/                          # React + TypeScript web application
│   ├── index.html
│   ├── package.json
│   ├── vite.config.ts                # Proxies /api to the local Spring Boot server
│   └── src/
│       ├── api.ts                    # Typed API requests and JWT handling
│       ├── App.tsx                   # Authentication and group expense screens
│       ├── main.tsx
│       ├── styles.css
│       └── types.ts                  # API request and response types
├── docs/
│   ├── architecture.md
│   ├── database-schema.md
│   ├── design.md
│   ├── project-brief.md
│   └── project-structure.md
├── src/
│   ├── main/
│   │   ├── java/com/example/expensesplit/
│   │   │   ├── ExpenseSplitApplication.java
│   │   │   ├── config/                 # Application-wide configuration
│   │   │   ├── controller/             # REST controllers and HTTP mapping
│   │   │   ├── dto/
│   │   │   │   ├── request/            # Validated incoming API payloads
│   │   │   │   └── response/           # Outgoing API payloads
│   │   │   ├── entity/                 # JPA persistence entities
│   │   │   ├── enums/                  # Domain and persistence enums
│   │   │   ├── exception/              # Domain exceptions and API error handling
│   │   │   ├── mapper/                 # Entity/domain/DTO mapping
│   │   │   ├── repository/             # Spring Data persistence interfaces
│   │   │   ├── security/               # Spring Security and JWT components
│   │   │   ├── service/                # Business use cases and transactions
│   │   │   └── validation/             # Reusable business input validation
│   │   └── resources/
│   │       ├── application.yml
│   │       └── db/migration/            # Versioned Flyway SQL migrations
│   └── test/java/com/example/expensesplit/
│       ├── controller/                 # REST/API integration tests
│       ├── repository/                 # Persistence integration tests
│       ├── security/                   # Authentication/authorization tests
│       └── service/                    # Domain and use-case tests
```

## Build stages

1. **Project foundation:** Maven build, application startup, environment-based PostgreSQL settings, and the initial Flyway schema.
2. **Security and users:** user persistence, BCrypt password hashing, registration/login, 15-minute JWT issuance and validation, and authorization tests.
3. **Groups and membership:** group creation, membership management, and member-only access rules.
4. **Expenses and splits:** expense creation, equal/exact/percentage split validation, deterministic rounding, and transactional persistence. **Implemented.**
5. **Balances and settlements:** derived balance queries, settlement recording/reversals, and greedy payment suggestions. **Implemented.**
6. **Hardening:** concurrency tests, error contract, database constraints, API documentation, and end-to-end verification.

Each stage should leave the project buildable and tested before the next stage begins. Do not add controller business logic: controllers call services, services coordinate repositories and transactions, and repositories handle persistence.

## Running the build

The Maven Wrapper pins the Maven distribution, so a separate global Maven installation is not required:

```powershell
.\mvnw.cmd test
```

Set `JAVA_HOME` to the installed JDK if it is not already configured in your environment. Spring Boot loads local PostgreSQL settings from `.env`; fill in `DB_PASSWORD` before starting the application. This file is excluded from Git. The compile/test build does not require a running database unless database-backed tests are added.

Run the frontend in a second terminal after starting the API:

```powershell
Set-Location .\frotend
npm install
npm run dev
```

The Vite development server prints its local URL and proxies API requests to `http://localhost:8080`. Use `npm run build` in `frotend/` to type-check and create the production bundle.
