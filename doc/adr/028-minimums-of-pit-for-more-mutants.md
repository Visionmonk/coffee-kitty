# How far do the minimums of PIT rise when the number of mutants grows?

## Decision Metadata

### Status

Accepted

### Date

2026-12-10

### Involved

* Sebastian Baltes (decision)
* Claude Code (analysis and implementation)

## Context

[ADR 010](010-thresholds-of-the-build.md) set both minimums of PIT, the mutation score and the test strength, to 90% for
33 mutants, so that the task fails at the fourth undetected mutant, and requires raising them when the number of mutants
grows. It does not say how far. PIT rounds a score to a whole percentage, so with 42 mutants, 38 detected mutants give
90%, and the task passes with four undetected mutants. ADR 010 stated that it still fails at the fourth.

## Considered Options

* Keep 90%, so that the task accepts more undetected mutants as the code grows.
* Raise both minimums to the smallest whole percentage at which the fourth undetected mutant fails the task.
* Require every mutant except the known survivor in `createInitialAdmin`.

## Decision(s)

Both minimums are the smallest whole percentage at which the fourth undetected mutant fails the task, and at least 90%
(the second option). For n mutants, this is the rounded score of n - 4 detected mutants plus 1. The third option fails
the build for a mutant that does not change the behavior, which code-slop and the review can judge, but PIT cannot.

## Consequences

* With 42 mutants, both minimums are 91%: 38 detected mutants give 90% and fail, and 39 give 93% and pass.
* A change that adds or removes mutants computes the minimums again and records the measurement in ADR 010. Below 33
  mutants, the minimums stay at 90%.
* A student who adds a domain service to `main` runs PIT with the minimums of `main`, which then accept a fourth
  undetected mutant only if the new code adds enough mutants.
