package io.github.dizag.magnifier.core.voice

/** What stands between a number and the next one that is not part of it. */
private val betweenNumbers = pattern("""^(?:$SAME_LINE[-–—]\s*|[ \u00A0]+(?:и[ \u00A0]+)?)(?=[\p{N}])""")
private val digits = pattern("""^\d+""")

/**
 * Reads the quantities that are followed by [end]. A number before the quantity that counts something else is left, and
 * the reading goes on after it.
 *
 * @param read what is said, or null when this is not an amount
 */
internal class QuantityRule(end: String, private val read: (Found, Quantity) -> String?) : TextRule {
    private val pattern = pattern(quantityPattern + end)

    override fun apply(text: String): String = buildString {
        var from = 0
        var afterOther = -1
        while (true) {
            val match = pattern.find(text, from) ?: break
            val found = Found(match, text)
            val start = match.range.first
            append(text.substring(from, start))
            val isInside = start != afterOther && found.isInsideNumber
            val other = if (isInside) "" else otherNumber(found)
            append(other.ifEmpty { said(found).takeUnless { isInside } ?: found.whole })
            from = if (other.isEmpty()) match.range.last + 1 else start + other.length
            afterOther = from
        }
        append(text.substring(from))
    }

    private fun said(found: Found): String? = found.quantity.let { if (it.hasName) read(found, it) else null }
}

/** The number at the front that is not part of the quantity, with what is after it, or empty when there is none. */
private fun otherNumber(found: Found): String {
    val quantity = found.quantity
    val number = when {
        isNumberOfPlace(found) -> digits.find(found.whole)?.value.orEmpty()
        quantity.hasTwoNumbers && !quantity.isRange -> found[1]
        else -> return ""
    }
    val between = betweenNumbers.find(found.whole.drop(number.length)) ?: return ""
    return number + between.value
}
