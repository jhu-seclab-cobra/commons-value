package edu.jhu.cobra.commons.value

// Design: docs/design-bounded-join.md#boundedjoinelementout-m-out-t-out-s--any

/**
 * An element of a [BoundedJoin] over members of type [M], type-set elements of type [T] and non-null summaries of
 * type [S].
 *
 * This hierarchy is separate from the closed [IValue] hierarchy. Up to `k` distinct exact members stay in [Members];
 * beyond `k`, or upon joining a [PastK] or [Unknown] element, the result is [PastK].
 *
 * @param M Member type.
 * @param T Type element of each type set.
 * @param S Summary type for non-kept members and unknown inputs.
 */
public sealed interface BoundedJoinElement<out M, out T, out S : Any> {
    /**
     * An exact set of members: empty for the bottom element, singleton for one exact value, or up to `k` distinct
     * members.
     *
     * @property members The exact members held by this element.
     */
    public data class Members<out M>(
        public val members: Set<M>,
    ) : BoundedJoinElement<M, Nothing, Nothing>

    /**
     * A past-K element holding retained generalized [kept] members, the normalized union [types] of all
     * contributions' type sets and an optional [summary] of non-kept members or unknown inputs.
     *
     * @property kept The canonical retained members.
     * @property types The normalized union of all contributed type sets.
     * @property summary The summary of non-kept members or unknown inputs, or `null` when none contributed.
     */
    public data class PastK<out M, out T, out S : Any>(
        public val kept: Set<M>,
        public val types: Set<T>,
        public val summary: S?,
    ) : BoundedJoinElement<M, T, S>

    /**
     * An independent unknown input over [types], which forces a [PastK] result with the policy's plain summary while
     * preserving eligible members joined alongside it.
     *
     * @property types The type set of this unknown input.
     */
    public data class Unknown<out T>(
        public val types: Set<T>,
    ) : BoundedJoinElement<Nothing, T, Nothing>
}
