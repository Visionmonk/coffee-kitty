# Where does the domain check the limits of the amount of a payment?

## Decision Metadata

### Status

Accepted

### Date

2026-12-10

### Involved

* Sebastian Baltes (decision)
* Claude Code (analysis and implementation)

## Context

[ADR 009](009-value-rules-on-the-domain-models.md) decided that a domain model declares each rule for a value as a Bean
Validation constraint on the property, and that the delta of `applyDelta` is the only rule in a domain service.
`Payment` is the domain model of two kinds of payment in the table `payments`. A deposit has a user and an amount from
1 to 100,000 euro cents (FR-4). A kitty adjustment has no user, and its amount can be negative but not zero. A
constraint on `Payment.amountCents` holds for both kinds, so it cannot state the limits of a deposit.

## Considered Options

* A constraint on `amountCents` with the limits of a deposit, which refuses every negative kitty adjustment.
* A property of `Payment` with `@AssertTrue` that chooses the limits by the kind of payment.
* Two domain models, one for each kind, over the table `payments`.
* A condition in the domain service of each kind of payment.

## Decision(s)

The domain service of each kind of payment checks the limits of the amount (the fourth option), because the limits
belong to an operation of FR-4, as the delta belongs to `applyDelta`:

* `Payment` declares the limits of a deposit as the constants `MIN_DEPOSIT_CENTS` and `MAX_DEPOSIT_CENTS` with the
  message `DEPOSIT_AMOUNT_MESSAGE`, and the domain service of the deposits throws a `ValidationException` with this
  message for an amount outside them, before it calls `DomainValidator.requireValid`.
* The constraints on `Payment.note` stay, because they hold for both kinds.
* The second option hides the rule in a property that only Bean Validation reads. The third option needs a second
  entity mapper and data port for one table.

## Consequences

* This ADR changes the decision of ADR 009 for the amount of a payment and its consequence that the delta of
  `applyDelta` is the only rule in a domain service.
* `ModelConstraintsTest` cannot check the limits of a deposit, so the unit tests of the domain service check them.
* A caller of `PaymentDataService` can store any amount that the CHECK constraints of migration V7 allow: no zero
  amount, and no negative deposit.
