package edu.jhu.cobra.commons.value

// Design: docs/design-trees.md#class--type-specifications

// A list of trees that is not empty consists of the weight of its first tree, that tree and the other trees.
private const val TREES_SIZE = 3

// A tree of weight above 1 consists of its first entry and its two subtrees.
private const val BRANCH_SIZE = 3

/** The first tree and suffix selected by a representation's immutable head read. */
internal class TreeHead<L, T>(val weight: Int, val tree: T, val rest: L?)

internal interface TreeFormat<L, T, E> {
    fun head(list: L?): TreeHead<L, T>?
    fun leaf(entry: E): T
    fun branch(entry: E, left: T, right: T): T
    fun link(weight: Int, tree: T, rest: L?): L
}

// A prepend shares the suffix and both children when the leading weights match.
internal fun <L, T, E> prependStoredTree(
    stored: L?,
    entry: E,
    format: TreeFormat<L, T, E>,
): L {
    val first = format.head(stored)
    val second = first?.let { format.head(it.rest) }
    if (first == null || second == null || first.weight != second.weight) {
        return format.link(1, format.leaf(entry), stored)
    }
    return format.link(parentWeight(first.weight), format.branch(entry, first.tree, second.tree), second.rest)
}

private fun parentWeight(child: Int): Int {
    val weight = 2L * child + 1
    check(weight <= Int.MAX_VALUE) { "Stored tree weight exceeds integer capacity" }
    return weight.toInt()
}

/**
 * One node of a complete binary tree. Both children are absent at a leaf.
 *
 * @property entry The caller's captured entry.
 * @property left The subtree read immediately after [entry].
 * @property right The subtree read after [left].
 */
public class StoredTree<out E> internal constructor(
    public val entry: E,
    public val left: StoredTree<E>? = null,
    public val right: StoredTree<E>? = null,
)

/**
 * A nonempty persistent list of trees. A null link represents the empty list.
 * Subclasses observing reads must preserve the original fields and their stability.
 *
 * @property weight The number of entries in [tree].
 * @property tree The first tree, whose root holds the newest entry.
 * @property rest The suffix following [tree].
 */
public open class StoredTreeLink<out E> protected constructor(
    public open val weight: Int,
    public open val tree: StoredTree<E>,
    public open val rest: StoredTreeLink<E>?,
) {
    internal companion object {
        fun <E> of(
            weight: Int,
            tree: StoredTree<E>,
            rest: StoredTreeLink<E>?,
        ): StoredTreeLink<E> = StoredTreeLink(weight, tree, rest)
    }
}

internal class StoredTreeFormat<E> : TreeFormat<StoredTreeLink<E>, StoredTree<E>, E> {
    override fun head(list: StoredTreeLink<E>?): TreeHead<StoredTreeLink<E>, StoredTree<E>>? =
        list?.let { TreeHead(it.weight, it.tree, it.rest) }

    override fun leaf(entry: E): StoredTree<E> = StoredTree(entry)

    override fun branch(entry: E, left: StoredTree<E>, right: StoredTree<E>): StoredTree<E> =
        StoredTree(entry, left, right)

    override fun link(weight: Int, tree: StoredTree<E>, rest: StoredTreeLink<E>?): StoredTreeLink<E> =
        StoredTreeLink.of(weight, tree, rest)
}

/**
 * Returns a new root with [entry] before this sequence, sharing earlier trees and the retained suffix.
 * The caller owns capture and must keep shared entries stable.
 *
 * @throws IllegalStateException if joining the leading trees would overflow the weight.
 */
public fun <E> StoredTreeLink<E>?.prepend(entry: E): StoredTreeLink<E> =
    prependStoredTree(this, entry, StoredTreeFormat())

/** Returns a fresh mutable list of the captured entries in preorder, newest first, or an empty list for null. */
public fun <E> StoredTreeLink<E>?.newestFirst(): MutableList<E> = ArrayList<E>().also { entries ->
    var link = this
    while (link != null) {
        link.tree.addEntries(entries)
        link = link.rest
    }
}

private fun <E> StoredTree<E>.addEntries(entries: MutableList<E>) {
    entries.add(entry)
    left?.addEntries(entries)
    right?.addEntries(entries)
}

/**
 * Encodes and checks a persistent list of trees in nested [ListVal] records.
 * The caller supplies entry conversion and a [propertyKey] for malformed record diagnostics.
 */
public class StoredTrees(
    private val propertyKey: String,
) {
    /** Returns the diagnostic for a caller rejecting an entry for [reason]. */
    public fun malformed(reason: String): String = "Malformed $propertyKey: $reason"

    /**
     * Returns a view of the list [value] named by [what].
     * @throws IllegalStateException if [value] is not a list or differs from the requested [size].
     */
    public fun asList(
        value: IValue,
        what: String,
        size: Int? = null,
    ): List<IValue> {
        val fields = (value as? ListVal)?.core ?: error(malformed("$what is not a list"))
        check(size == null || fields.size == size) { malformed("$what holds ${fields.size} parts, not $size") }
        return fields
    }

    /**
     * Returns the string in [value] named by [what].
     * @throws IllegalStateException if [value] is not a string.
     */
    public fun text(
        value: IValue,
        what: String,
    ): String = (value as? StrVal)?.core ?: error(malformed("$what is not a string"))

    /**
     * Returns the nonnegative integer in [value] named by [what].
     * @throws IllegalStateException if [value] is not an integer in 0 through [Int.MAX_VALUE].
     */
    public fun asInt(
        value: IValue,
        what: String,
    ): Int {
        val core = (value as? IntVal)?.core ?: error(malformed("$what is not an integer"))
        check(core in 0..Int.MAX_VALUE) { malformed("$what $core outside 0..${Int.MAX_VALUE}") }
        return core.toInt()
    }

    /**
     * Prepends [entry] using [encodeEntry] once. A null [stored] denotes an empty list.
     * The result shares old lists, which the caller must keep stable.
     *
     * @throws IllegalStateException if either leading link has an invalid shape or weight, or a join overflows.
     */
    public fun <E> encode(
        stored: ListVal?,
        entry: E,
        encodeEntry: (E) -> IValue,
    ): ListVal = prependStoredTree(stored, { encodeEntry(entry) }, format) as ListVal

    private val format = object : TreeFormat<IValue, IValue, () -> IValue> {
        override fun head(list: IValue?) = firstTree(list)

        override fun leaf(entry: () -> IValue) = ListVal(entry())

        override fun branch(entry: () -> IValue, left: IValue, right: IValue) = ListVal(entry(), left, right)

        override fun link(weight: Int, tree: IValue, rest: IValue?) = ListVal(weight.intVal, tree, rest ?: ListVal())
    }

    /** The first tree of [trees], null when [trees] is empty; it reads at most three elements. */
    private fun firstTree(trees: IValue?): TreeHead<IValue, IValue>? {
        val parts = if (trees == null) emptyList() else asList(trees, "list of trees")
        if (parts.isEmpty()) return null
        check(parts.size == TREES_SIZE) { malformed("a list of trees holds ${parts.size} parts, not $TREES_SIZE") }
        val weight = asInt(parts[0], "tree weight")
        check(weight > 0 && (weight.toLong() and (weight + 1L)) == 0L) {
            malformed("tree weight $weight is not one less than a power of two")
        }
        return TreeHead(weight, parts[1], parts[2])
    }

    /**
     * Checks [trees] and calls [capture] once per entry in preorder to build a typed root, or null for an empty list.
     * The caller validates each entry and captures any mutable content it needs to retain.
     *
     * @throws IllegalStateException if a link, weight, weight order or tree shape is invalid.
     */
    public fun <E> decode(
        trees: ListVal,
        capture: (IValue) -> E,
    ): StoredTreeLink<E>? {
        val heads = ArrayList<Pair<Int, StoredTree<E>>>()
        visitLinks(trees) { weight, tree -> heads += weight to decodeTree(tree, weight, capture) }
        var root: StoredTreeLink<E>? = null
        for ((weight, tree) in heads.asReversed()) root = StoredTreeLink.of(weight, tree, root)
        return root
    }

    private inline fun visitLinks(trees: ListVal, visit: (Int, IValue) -> Unit) {
        var next = firstTree(trees)
        var previous = 0
        var position = 0
        while (next != null) {
            val weight = next.weight
            check(weight > previous || position == 1 && weight == previous) {
                malformed("tree weight $weight follows tree weight $previous")
            }
            visit(weight, next.tree)
            position++
            previous = weight
            next = firstTree(next.rest)
        }
    }
}

private fun StoredTrees.treeParts(tree: IValue, weight: Int): List<IValue> =
    asList(tree, "tree of weight $weight", size = if (weight == 1) 1 else BRANCH_SIZE)

private fun <E> StoredTrees.decodeTree(
    tree: IValue,
    weight: Int,
    capture: (IValue) -> E,
): StoredTree<E> {
    val parts = treeParts(tree, weight)
    val entry = capture(parts[0])
    if (weight == 1) return StoredTree(entry)
    return StoredTree(entry, decodeTree(parts[1], weight / 2, capture), decodeTree(parts[2], weight / 2, capture))
}
