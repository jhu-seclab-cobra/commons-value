package edu.jhu.cobra.commons.value

// Design: docs/design-bounded-join.md#boundedjoinm-t-s--any

/**
 * The least-upper-bound join over [BoundedJoinElement] values bounded by [k] exact members.
 *
 * Up to [k] distinct exact members stay in [BoundedJoinElement.Members]. More than [k] distinct exact members, a
 * [BoundedJoinElement.PastK] input, a [BoundedJoinElement.Unknown] input or a forced past-K request produces a
 * [BoundedJoinElement.PastK] value holding the generalized retained members, the normalized union of all type sets
 * and an optional summary of the members not kept.
 *
 * @param M Member type.
 * @param T Type element of each type set.
 * @param S Summary type for non-kept members and unknown inputs.
 * @param k Maximum number of distinct exact members kept before switching to past-K form; must be at least 1.
 * @param policy Caller-supplied rules for retention, type sets, generalization and summary combination.
 */
public class BoundedJoin<M, T, S : Any>(
    private val k: Int,
    private val policy: BoundedJoinPolicy<M, T, S>,
) {
    init {
        require(k >= 1) { "K must be at least 1, was $k" }
    }

    /**
     * Joins [values] in one pass over the inputs and one pass over distinct exact members when switching past [k].
     *
     * @param values The elements to join; an empty iterable yields empty [BoundedJoinElement.Members].
     * @param forcePastK Forces a [BoundedJoinElement.PastK] result even when all inputs are exact within [k].
     * @return The least upper bound of [values].
     */
    public fun join(
        values: Iterable<BoundedJoinElement<M, T, S>>,
        forcePastK: Boolean = false,
    ): BoundedJoinElement<M, T, S> {
        val members = LinkedHashSet<M>()
        val kept = LinkedHashSet<M>()
        val types = LinkedHashSet<T>()
        var pastK = forcePastK
        var summary: S? = null
        for (value in values) {
            when (value) {
                is BoundedJoinElement.Members -> {
                    members += value.members
                }

                is BoundedJoinElement.PastK -> {
                    pastK = true
                    kept += value.kept
                    types += value.types
                    summary = mergeSummary(summary, value.summary)
                }

                is BoundedJoinElement.Unknown -> {
                    pastK = true
                    summary = policy.plainSummary
                    types += value.types
                }
            }
        }
        if (!pastK && members.size <= k) return BoundedJoinElement.Members(members)
        val mergedSummary = classifyMembers(members, kept, types, summary)
        return BoundedJoinElement.PastK(kept, policy.normalizeTypes(types), summary = mergedSummary)
    }

    private fun classifyMembers(
        members: Set<M>,
        kept: MutableSet<M>,
        types: MutableSet<T>,
        initialSummary: S?,
    ): S? {
        var summary = initialSummary
        for (member in members) {
            types += policy.typesOf(member)
            if (policy.keeps(member)) {
                kept += policy.generalize(member)
            } else if (summary != policy.plainSummary) {
                summary = mergeSummary(summary, policy.summaryOf(member) ?: policy.plainSummary)
            }
        }
        return summary
    }

    private fun mergeSummary(
        left: S?,
        right: S?,
    ): S? =
        when {
            left == null -> right
            right == null || left == policy.plainSummary -> left
            right == policy.plainSummary -> right
            else -> policy.combineSummary(left, right)
        }
}
