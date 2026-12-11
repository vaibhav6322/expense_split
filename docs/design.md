# Product Design

## Purpose

The app helps members of a group record shared expenses, understand who owes whom, and settle outstanding debts with fewer payments.

## Primary users and flow

1. A user registers or signs in.
2. The user creates a group and invites or adds members.
3. A group member records an expense, including its payer, total amount, description, and split method.
4. The app validates the split, saves the expense, and recalculates the affected group balances.
5. Members view group expenses and balances.
6. Members can record a settlement payment. The app updates the outstanding balances.

## Core capabilities

### Accounts and groups

- Register and authenticate users.
- Create groups and manage group membership.
- Restrict group expense and balance access to group members.
- Allow the group creator to add or remove registered members; other members can leave themselves. A member leaving is deactivated, not deleted.
- Keep the group creator from leaving until an ownership-transfer workflow is available.

### Expenses and splits

Each expense has one payer, a positive total amount, a group, and one or more participants with assigned shares.

Supported split methods:

- **Equal:** divide the total across selected participants. Any indivisible remainder is assigned deterministically so shares add up exactly to the expense total.
- **Exact amounts:** accept a share amount for each participant and require the shares to add up exactly to the total.
- **Percentages:** accept a percentage for each participant and require the percentages to total 100%; convert them to currency amounts using a deterministic remainder rule so the shares add up exactly to the total.

Amounts are represented as currency decimals, not binary floating-point values. Use the currency's standard minor-unit precision, obtained from Java's ISO currency metadata. For equal splits, distribute leftover minor units by participant UUID order. For percentage splits, round each raw share down to the currency's minor unit, then distribute remaining minor units by largest fractional remainder, breaking ties by participant UUID order.

### Balances and settlements

- A payer is credited for the expense they covered; each participant is charged their assigned share.
- Keep each member's net position within a group up to date as expenses and settlements are recorded.
- Generate suggested payments by matching members who owe money with members who are owed money, using a greedy max-heap approach.
- Record actual settlement payments separately from suggested payments so the app does not treat a suggestion as a completed payment.

The greedy approach is intended to reduce the number of transfers. Whether it guarantees a globally minimum number for all possible balance sets must be established by the algorithm design and tests; a greedy heuristic alone should not be described as a proof of a global minimum.

## Important business rules

- Only group members may view or change that group's data.
- The expense payer must be a member of the group.
- Expense participants must be members of the group.
- Split shares must be non-negative and sum exactly to the expense total after rounding.
- A settlement must involve members of the same group and cannot exceed the amount the payer owes the recipient.
- Adding an expense or settlement and updating corresponding balances must succeed or fail together.
- Historical expenses and settlements should remain auditable; balance changes should be traceable to those records.
- Expenses and settlements are append-only. Correct an incorrect record by recording a full reversal, then create the corrected record; reversal and replacement must be saved in one transaction when both are supplied.
- Leaving a group marks the membership inactive instead of deleting it. Historical balances remain associated with that member, and only active members may create new expenses or record settlements.

## Initial exclusions

The first version does not assume payment-provider integration, multi-currency conversion, recurring expenses, notifications, or a frontend technology. These can be considered separately if they become requirements.
