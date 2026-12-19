# Bounded join

`BoundedJoin`, `BoundedJoinElement` and `BoundedJoinPolicy` in package `edu.jhu.cobra.commons.value` compute the least-upper-bound join over exact member sets bounded by `k`. The types are outside the closed `IValue` hierarchy, name no source language and read no field of a consumer. The consumer supplies the member type `M`, the type-set element type `T`, the non-null summary type `S` and the policy functions for retention, generalization, type-set normalization and summary combination.

## Elements and Policy

- `BoundedJoinElement<out M, out T, out S : Any>` has three cases:
  - `Members(members: Set<M>)` holds an exact member set: empty for bottom, singleton for one exact value, or up to `k` distinct exact members.
  - `PastK(kept: Set<M>, types: Set<T>, summary: S?)` holds canonical retained members, the normalized union of all contributed type sets and an optional summary of non-kept members or unknown inputs.
  - `Unknown(types: Set<T>)` stands for an independent unknown input over `types`.
- `BoundedJoinPolicy<M, T, S : Any>` carries `keeps`, `typesOf`, `plainSummary`, `generalize` (default identity), `summaryOf` (default `null`), `combineSummary` (default returning `plainSummary`) and `normalizeTypes` (default identity).
- `BoundedJoin<M, T, S : Any>(k, policy)` requires `k >= 1` (`IllegalArgumentException` otherwise) and exposes `join(values, forcePastK = false)`.

## Join

**Problem** — Given a finite iterable `values` of `BoundedJoinElement<M, T, S>` and a boolean `forcePastK`, return the least upper bound of `values` under the bound `k` and `policy`.

**Steps**

1. Allocate insertion-ordered sets `members`, `kept` and `types`, set `pastK = forcePastK` and set `summary = null`.
2. Walk `values` once:
   1. For `Members(ms)`, add every element of `ms` to `members`.
   2. For `PastK(ks, ts, s)`, set `pastK = true`, add `ks` to `kept`, add `ts` to `types` and set `summary = mergeSummary(summary, s)`.
   3. For `Unknown(ts)`, set `pastK = true`, set `summary = policy.plainSummary` and add `ts` to `types`.
3. If `!pastK` and `members.size <= k`, return `Members(members)`.
4. Walk each distinct `member` in `members` once:
   1. Add `policy.typesOf(member)` to `types`.
   2. If `policy.keeps(member)` is true, add `policy.generalize(member)` to `kept`.
   3. Otherwise, if `summary != policy.plainSummary`, set `summary = mergeSummary(summary, policy.summaryOf(member) ?: policy.plainSummary)`.
5. Return `PastK(kept, policy.normalizeTypes(types), summary)`.

**Summary combination** — `mergeSummary(left, right)` returns `right` when `left` is `null`, `left` when `right` is `null` or `left == policy.plainSummary`, `right` when `right == policy.plainSummary`, and `policy.combineSummary(left, right)` otherwise.

## Invariants

- Empty `values` with `forcePastK = false` yields `Members(emptySet())` (the join identity) with zero policy calls.
- Any `Members` result within `k` invokes no policy function and preserves insertion order of distinct members.
- Each distinct exact member in a past-K join calls `typesOf` and `keeps` once; `generalize` runs once per distinct kept member; `summaryOf` runs at most once per distinct non-kept member and is skipped once `summary == policy.plainSummary`; `normalizeTypes` runs once per past-K join.
- When `generalize` and `normalizeTypes` are idempotent and `combineSummary` is associative, commutative and idempotent with `plainSummary` absorbing, `join` is associative, commutative and idempotent and returns the same result in every grouping and input order.
- Retained members from `PastK` inputs are never reclassified, and an `Unknown` input preserves eligible members joined alongside it.

## Complexity

One pass over `values` and, when past `k`, one pass over the distinct exact members collected in `members`, with O(n + m) auxiliary space for `n` distinct exact members and `m` retained members and type elements.

## Cases

| Input | Result |
|-------|--------|
| Empty iterable, `forcePastK = false` | `Members(emptySet())` |
| Up to `k` distinct exact members, no `PastK` or `Unknown` | `Members(union)` |
| More than `k` distinct exact members, all kept | `PastK(generalized, normalizedTypes, summary = null)` |
| More than `k` distinct exact members with non-kept members | `PastK(generalizedKept, normalizedTypes, mergedSummary)` |
| Any `PastK` input | `PastK` preserving prior `kept`, `types` and merged `summary` |
| Any `Unknown(ts)` input | `PastK` retaining eligible members with `summary = plainSummary` |
| `forcePastK = true` with at most `k` members | `PastK` over those members |
| `k < 1` at construction | `IllegalArgumentException` |
