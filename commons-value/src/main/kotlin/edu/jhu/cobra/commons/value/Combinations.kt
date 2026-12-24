package edu.jhu.cobra.commons.value

// Design: docs/design-sequences.md#foreachcombinationgroups-action

/**
 * Runs [action] on each combination that takes one element from every list in [groups], in group order, one
 * combination at a time.
 *
 * When any list in [groups] is empty, [action] does not run. When [groups] is empty, [action] runs once with an
 * empty list. The call carries no source-language rule: the caller chooses the element lists and handles each
 * combination.
 *
 * @param groups The ordered lists of choices, one list per position in each combination.
 * @param action Called once per combination with a fresh list holding one chosen element per position.
 */
public inline fun <T> forEachCombination(
    groups: List<List<T>>,
    action: (List<T>) -> Unit,
) {
    if (groups.any { it.isEmpty() }) return
    val indices = IntArray(groups.size)
    while (true) {
        action(groups.indices.map { groups[it][indices[it]] })
        var position = groups.size - 1
        while (position >= 0 && ++indices[position] == groups[position].size) indices[position--] = 0
        if (position < 0) return
    }
}
