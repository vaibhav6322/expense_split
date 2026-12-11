# Expense Split & Settle App — Project Brief

## Project statement

The following is the original project description and the baseline for what we are building:

> Expense Split & Settle App | Java, Spring Boot,JWT,REST APIs  
> • Designed a greedy max-heap debt-simplification algorithm that collapses group expenses into the minimum number  
> of settlement payments  
> • Built an expense-splitting engine supporting equal, exact-amount, and percentage-based splits, with real-time  
> balance recalculation across multi-member groups  
> • Designed a normalized schema for users, groups, expenses, and balances; wrapped updates in @Transactional  
> operations to prevent race conditions under concurrent expense additions

## Agreed project direction

- **Backend:** Java with Spring Boot
- **API style:** REST
- **Authentication:** JWT-based authentication
- **Database:** PostgreSQL
- **Core domain:** users, groups, group membership, expenses, expense splits, balances, and settlements
- **Core behavior:** support equal, exact-amount, and percentage-based expense splits; update group balances when expenses are added; and calculate suggested settlement payments
- **Consistency:** keep related expense and balance changes in a database transaction

## Scope note

This brief records the requested outcomes, not a claim that implementation or validation has already happened. The exact API endpoints, business rules, and database structure will be refined as we design and build the project.
