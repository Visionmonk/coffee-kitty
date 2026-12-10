# How does the data adapter raise a balance without losing a concurrent raise?

## Decision Metadata

### Status

Accepted

### Date

2026-12-10

### Involved

* Sebastian Baltes (decision)
* Claude Code (analysis and implementation)

## Context

Until 2026-12-10, `BalanceDataServiceImpl` inserted a missing balance row, read the row with a locking query
(`PESSIMISTIC_WRITE`), added the amount to the entity, and saved the entity. If the transaction had read the balance
before, Hibernate returned the entity from the persistence context. The query locked the row but did not refresh the
entity, so the adapter wrote the old balance plus the amount: With a balance of 100, a read, a raise of 100 that another
transaction committed, and a raise of 100, the balance became 200 instead of 300. No test failed when the lock was
removed, and a violated constraint, such as an unknown user, crossed the data port as an exception of Spring. Unlike
`applyDelta`, which checks the current coffee count under the lock, no domain service decides anything on the current
value of a balance.

## Considered Options

* Keep reading the row under a lock, and refresh the entity after the locking query.
* Raise a balance with one `INSERT ... ON CONFLICT DO UPDATE` statement, which inserts a missing row or adds the amount.
* Insert a missing row with `ON CONFLICT DO NOTHING`, and add the amount with one `UPDATE` statement.

## Decision(s)

The adapter adds the amount with one `UPDATE` statement (the third option), because the domain needs no current value,
and a statement cannot work on a stale entity. In PostgreSQL, the `UPDATE` waits for the row lock of another
transaction, adds the amount to the balance that this transaction committed, and holds the lock until the transaction
ends. The second option saves a statement, but PostgreSQL checks the CHECK constraints against the row to insert before
it looks for a conflict. On 2026-12-10, `INSERT INTO kitty_balance (balance_cents) VALUES (-100) ON CONFLICT ...`
failed for a kitty balance of 1,000, so that statement could never lower the kitty balance.

* The `UPDATE` clears the persistence context (`clearAutomatically`), so a later read in the same transaction loads the
  raised balance instead of an entity that the transaction read before.
* The insert first writes the pending changes of the transaction (`flushAutomatically`), such as a new user. Hibernate
  flushed them without the setting too, because Spring Boot starts Hibernate through JPA, and the setting states the
  order in the repository.
* The adapter translates a `DataIntegrityViolationException` into a `DataConstraintException`, as `CrudDataServiceImpl`
  does. The exception names the class of the JPA entity, because a balance has no domain model.
* The repositories no longer have the locking queries `findForUpdateByUserId` and `findForUpdateById`.

## Consequences

* The lock order stays: A transaction that raises both balances raises the balance of the user first, because each
  `UPDATE` holds its row lock until the transaction ends.
* The clear detaches every entity that the transaction has loaded. A data adapter reads and maps an entity within one
  call, so no adapter keeps an entity across a raise.
* A raise with a negative amount lowers a balance. The CHECK constraint of the kitty balance refuses a negative kitty
  balance with a `DataConstraintException`.
* `BalanceDataServiceIntegrationTest` checks concurrent raises, a raise after a read, and the translated exceptions.
  ADR 010 has the measurements of its concurrency test.
