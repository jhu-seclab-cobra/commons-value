package edu.jhu.cobra.commons.value

// Design: docs/design-primitive-operations.md#boolean-operations-boolval

/**
 * Returns the logical negation of this [BoolVal].
 *
 * @return [BoolVal.F] if this value is `true`, [BoolVal.T] if this value is `false`.
 */
public operator fun BoolVal.not(): BoolVal = (!core).boolVal

/**
 * Returns the logical conjunction of this [BoolVal] and [other].
 *
 * @param other The right-hand [BoolVal] operand.
 * @return [BoolVal.T] when both operands are `true`, [BoolVal.F] otherwise.
 */
public infix fun BoolVal.and(other: BoolVal): BoolVal = (core and other.core).boolVal

/**
 * Returns the logical disjunction of this [BoolVal] and [other].
 *
 * @param other The right-hand [BoolVal] operand.
 * @return [BoolVal.T] when either operand is `true`, [BoolVal.F] otherwise.
 */
public infix fun BoolVal.or(other: BoolVal): BoolVal = (core or other.core).boolVal

/**
 * Returns the logical exclusive disjunction of this [BoolVal] and [other].
 *
 * @param other The right-hand [BoolVal] operand.
 * @return [BoolVal.T] when the operands differ, [BoolVal.F] when they are equal.
 */
public infix fun BoolVal.xor(other: BoolVal): BoolVal = (core xor other.core).boolVal
