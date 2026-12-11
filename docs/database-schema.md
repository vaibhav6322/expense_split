# Database Schema

The initial PostgreSQL schema is created by Flyway migration [`V1__create_expense_split_schema.sql`](../src/main/resources/db/migration/V1__create_expense_split_schema.sql). UUID primary keys are supplied by the application. Monetary values use `NUMERIC(19, 4)`; Java code must use `BigDecimal`. Business calculations use each ISO currency's standard minor-unit precision.

## Relationships

```mermaid
erDiagram
    USER_ACCOUNTS ||--o{ EXPENSE_GROUPS : creates
    USER_ACCOUNTS ||--o{ GROUP_MEMBERS : joins
    EXPENSE_GROUPS ||--o{ GROUP_MEMBERS : contains
    GROUP_MEMBERS ||--o{ EXPENSES : pays_or_records
    EXPENSES ||--|{ EXPENSE_SHARES : allocates
    GROUP_MEMBERS ||--o{ EXPENSE_SHARES : owes_share
    GROUP_MEMBERS ||--o{ SETTLEMENTS : pays_receives_or_records
    EXPENSE_GROUPS ||--o{ SETTLEMENTS : contains
```

Composite foreign keys ensure that expense payers, creators, share participants, and settlement participants/recorders are members of the relevant group. Historical rows are not cascade-deleted through user or group deletion.

## Tables

| Table | Purpose | Important constraints |
|---|---|---|
| `user_accounts` | Login identity and profile | Case-insensitive unique email; stores only a password hash |
| `expense_groups` | Group identity, creator, and currency | Currency code is three uppercase letters |
| `group_members` | Current and historical group membership | `(group_id, user_id)` is the primary key; `left_at` marks an inactive membership without deleting history |
| `expenses` | Expense header and payer | Positive total; split method is `EQUAL`, `EXACT`, or `PERCENTAGE` |
| `expense_shares` | Final amount allocated to each participant | Non-negative share; one row per participant per expense; optional percentage input |
| `settlements` | Recorded payment between group members | Positive amount; payer and recipient must differ |
| `expense_reversals` | Full reversal of an expense | At most one reversal per expense; original expense and shares remain unchanged |
| `settlement_reversals` | Full reversal of a settlement | At most one reversal per settlement; original settlement remains unchanged |

Each group has one recognized ISO 4217 currency code. Currency conversion is not part of this schema. For equal splits, distribute leftover minor units by participant UUID order. For percentage splits, round raw shares down to the currency minor unit, then distribute remaining minor units by largest fractional remainder, breaking ties by participant UUID order. Exact shares must use the currency's minor-unit scale. The application must enforce that shares sum to the expense total and that percentage inputs total 100%; these cross-row rules are enforced in the expense service.

Expenses and settlements are append-only. Correct an erroneous record with a full reversal followed by a corrected record, saving both atomically where applicable. When a member leaves, set `group_members.left_at`; historical rows remain attached to the membership. Services must distinguish active members from historical participants when authorizing new activity.

## Balance view

`group_member_balances` derives a row for every recorded group member, including members who have left:

- Positive `net_balance`: the group owes this member.
- Negative `net_balance`: this member owes the group.
- Zero: the member has no net amount due.

It adds amounts paid for expenses, subtracts assigned expense shares, adds settlements paid, and subtracts settlements received. A reversal contributes the exact opposite of its original expense or settlement. Suggested settlement payments are computed from these balances; suggestions are not persisted as completed payments.

## Applying the migration

Flyway applies the migration automatically when the Spring Boot application starts and connects to PostgreSQL. Configure `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for the database before startup. The Maven test/build can run without a database while there are no database-backed tests.
