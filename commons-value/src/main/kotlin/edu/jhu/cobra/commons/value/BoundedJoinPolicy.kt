package edu.jhu.cobra.commons.value

// Design: docs/design-bounded-join.md#boundedjoinpolicym-t-s--any

/**
 * Caller-supplied member, type-set and summary rules for [BoundedJoin].
 *
 * [generalize] must be idempotent on kept members, [normalizeTypes] must be idempotent on type-set unions, and
 * [combineSummary] must be associative, commutative and idempotent with [plainSummary] as its absorbing element so
 * that the join depends only on the joined inputs, independent of grouping and input order.
 *
 * @param M Member type.
 * @param T Type element of each type set.
 * @param S Summary type for non-kept members and unknown inputs.
 * @property keeps Reports whether a member stays in [BoundedJoinElement.PastK.kept] past `k`.
 * @property typesOf Gives the type set contributed by an exact member.
 * @property plainSummary The absorbing summary contributed by an [BoundedJoinElement.Unknown] input or a non-kept
 *   member whose [summaryOf] returns `null`.
 * @property generalize Maps a kept member to the canonical form held past `k`; defaults to identity.
 * @property summaryOf Reads the summary contributed by a non-kept member, or `null` to contribute [plainSummary].
 * @property combineSummary Combines two non-null, non-plain summaries; defaults to returning [plainSummary].
 * @property normalizeTypes Normalizes the accumulated union of type sets; defaults to identity.
 */
public class BoundedJoinPolicy<M, T, S : Any>(
    public val keeps: (M) -> Boolean,
    public val typesOf: (M) -> Set<T>,
    public val plainSummary: S,
    public val generalize: (M) -> M = { it },
    public val summaryOf: (M) -> S? = { null },
    public val combineSummary: (S, S) -> S = { _, _ -> plainSummary },
    public val normalizeTypes: (Set<T>) -> Set<T> = { it },
)
