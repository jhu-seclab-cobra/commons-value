package edu.jhu.cobra.commons.value

// Design: docs/design-conversions.md#decimal-prefix-extension-function

/**
 * The longest prefix of this text that is a signed decimal number, or `null` when there is none.
 *
 * The prefix has an optional sign (`+` or `-`), integer digits, an optional decimal point with fraction
 * digits, and an optional exponent (`e` or `E`, an optional sign, digits). It needs at least one integer or
 * fraction digit. An exponent without digits is not part of the prefix. The text is read as given: no
 * leading or trailing whitespace is skipped.
 *
 * Examples: `"5abc"` gives `"5"`, `"-.5e+3x"` gives `"-.5e+3"`, `"1."` gives `"1."`, `"1e"` gives `"1"`,
 * `"abc"` and `"."` give `null`.
 *
 * @return The prefix as a substring of this text, or `null` when no prefix exists.
 */
public fun String.decimalPrefix(): String? {
    var index = if (firstOrNull() == '+' || firstOrNull() == '-') 1 else 0
    val integerDigits = countDigitsFrom(index)
    index += integerDigits
    var fractionDigits = 0
    if (index < length && this[index] == '.') {
        fractionDigits = countDigitsFrom(index + 1)
        index += 1 + fractionDigits
    }
    if (integerDigits + fractionDigits == 0) return null
    return substring(0, exponentEnd(index))
}

// The end of a well-formed exponent starting at `from`, or `from` itself when there is none.
private fun String.exponentEnd(from: Int): Int {
    if (from >= length || (this[from] != 'e' && this[from] != 'E')) return from
    var index = from + 1
    if (index < length && (this[index] == '+' || this[index] == '-')) index++
    val exponentDigits = countDigitsFrom(index)
    return if (exponentDigits == 0) from else index + exponentDigits
}

private fun String.countDigitsFrom(start: Int): Int {
    var index = start
    while (index < length && this[index] in '0'..'9') index++
    return index - start
}
