# Backend Architecture

## Overview

Build the first version as a layered Spring Boot REST application backed by PostgreSQL. Use Spring MVC controllers for HTTP/JSON, services for business use cases and transactions, and repositories for persistence. A modular monolith keeps deployment and transactions straightforward while maintaining clear boundaries between authentication, groups, expenses, balances, and settlements. This API does not require server-rendered MVC views.

```text
HTTP client
    |
    v
Spring Security (JWT authentication and authorization)
    |
    v
REST controllers
    |
    v
Application services (@Transactional use cases)
    |
    +--> Domain validation and split / settlement logic
    |
    v
Spring Data repositories
    |
    v
PostgreSQL
```

## Logical components

- **API layer:** request/response DTOs, validation, controllers, and consistent HTTP error responses.
- **Security layer:** user identity from JWTs, BCrypt password hashing, and group-membership authorization.
- **Application layer:** use cases for users, groups, expenses, balance queries, and settlements. Transaction boundaries belong here.
- **Domain layer:** expense split validation, currency arithmetic, balance calculations, and debt simplification.
- **Persistence layer:** repository interfaces and PostgreSQL mappings.
- **Database migration layer:** versioned schema migrations, such as Flyway, to make database changes repeatable.

Controllers should delegate business operations to services. Persistence entities should not be used as public API request or response models.

The Maven project layout, package responsibilities, and staged implementation order are documented in [project-structure.md](./project-structure.md).

## Data model outline

Use normalized relational tables, with foreign keys and appropriate uniqueness constraints:

- **user_accounts:** identity, case-insensitive unique email, encoded password, and display name.
- **expense_groups:** group name, creator, and a single ISO currency code for that group.
- **group_members:** group-to-user membership, with a unique constraint on the pair and an optional leave timestamp to retain historical membership.
- **expenses:** group, payer, creator, amount, description, split method, and timestamps.
- **expense_shares:** expense, participant, final currency share, and optional original percentage.
- **settlements:** group, paying member, receiving member, recorder, amount, and timestamps.
- **expense_reversals / settlement_reversals:** append-only full reversals that preserve original records and allow corrected entries to be recorded.

The initial migration creates a `group_member_balances` database view derived from expenses, shares, settlements, and reversals. A positive balance means the member is owed money; a negative balance means they owe money. The view retains balances for inactive members and avoids maintaining duplicate balance state while the application is small.

See [database-schema.md](./database-schema.md) for the initial ER diagram, constraints, balance sign convention, and migration behavior.

The initial JPA entities live in `entity/`. They use lazy single-valued associations, application-assigned UUIDs, embedded composite identifiers for membership and expense shares, and no delete cascades. Split totals, active-membership checks, currency rounding, settlement overpayment prevention, and append-only reversal workflows remain service-layer responsibilities.

Use PostgreSQL `NUMERIC` and Java `BigDecimal` for monetary values. Define currency precision and rounding explicitly. Do not use `float` or `double` for money.

## Transaction and concurrency approach

Expense creation must validate membership and split totals, persist the expense and shares, and update any maintained balance data within one service-level `@Transactional` operation.

For concurrent changes to the same group, use an explicit concurrency strategy when maintaining balance snapshots (for example, locking the relevant group or balance rows, or using optimistic versioning with retries). A transaction alone does not automatically prevent every race condition. Keep the underlying expense and settlement records as the auditable source of truth.

Settlement creation must atomically validate the current debt, persist the settlement, and update maintained balance data. Use database constraints and appropriate locking/version checks to prevent concurrent settlements from overpaying a debt.

## API and security direction

- Expose versioned REST endpoints under `/api/v1`.
- Use short-lived JWT access tokens; never store raw passwords or signing secrets in source control.
- Authenticate requests with Spring Security and authorize group operations against persisted membership.
- Validate request DTOs at the API boundary and return a consistent error format.
- Keep API responses explicit about money values and split shares.

Authentication is available at `POST /api/v1/auth/register` and `POST /api/v1/auth/login`; both return a 15-minute HS256 bearer token. Group operations are exposed at `POST/GET /api/v1/groups` and `GET /api/v1/groups/{groupId}`. Membership is managed at `POST /api/v1/groups/{groupId}/members`, `DELETE /api/v1/groups/{groupId}/members/me`, and `DELETE /api/v1/groups/{groupId}/members/{userId}`. The creator manages membership; only active members can access a group, and only registered users can be added. All routes except registration and login require a valid bearer token. The signing key is Base64-encoded and must decode to at least 32 bytes; keep it in the ignored local `.env` file or a production secret manager.

## Reliability and verification

- Use database migrations rather than relying on automatic production schema generation.
- Add unit tests for split validation, rounding, balance changes, and debt simplification.
- Add integration tests for persistence, transaction rollback, authorization, and concurrent expense/settlement updates.
- Verify that the greedy settlement algorithm reduces transfers for supported cases and document its limits; do not claim a mathematical minimum unless the algorithm and proof support that claim.
- Keep secrets and environment-specific database configuration outside the repository.
