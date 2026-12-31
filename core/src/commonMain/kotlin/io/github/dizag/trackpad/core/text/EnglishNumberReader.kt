package io.github.dizag.trackpad.core.text

/** [digits] are for the [words] words from [at] on. A [small] one is below ten and whole. */
internal class EnglishNumber(val at: Int, val words: Int, val digits: String, val small: Boolean = false)

/** Reads one number from the word at [start] on. */
internal class EnglishNumberReader(private val words: EnglishWords, private val start: Int) {
    /** The next word to read. */
    private var next = start

    /** Null if there is no number at [start]. */
    fun read(): EnglishNumber? = digitByDigit() ?: decimal()

    private fun digitByDigit(): EnglishNumber? {
        var end = start
        while (digitAt(end) != null && word(end + 1) !in SCALES && word(end + 1) != "point") end++
        if (end - start < FEWEST_DIGITS) return null
        return EnglishNumber(start, end - start, (start..<end).joinToString("") { digitAt(it).toString() })
    }

    private fun decimal(): EnglishNumber? {
        val whole = whole() ?: return null
        val fraction = fraction()
        val small = fraction.isEmpty() && next == start + 1 && digitAt(start) != null
        return EnglishNumber(start, next - start, whole + fraction, small)
    }

    private fun fraction(): String {
        if (word(next) != "point") return ""
        val point = next++
        val digits = StringBuilder()
        while (true) digits.append(digitAt(next) ?: break).also { next++ }
        if (digits.isEmpty()) belowHundred()?.let(digits::append)
        if (digits.isEmpty()) {
            next = point
            return ""
        }
        return ".$digits"
    }

    private fun whole(): String? {
        if (word(start) == "zero") {
            next++
            return "0"
        }
        val first = if (word(start) == "a") aHundred() else year() ?: belowThousand()
        return first?.let(::withScales)
    }

    /** "a hundred" is a number only when more of it follows. */
    private fun aHundred(): Long? {
        if (word(start + 1) != "hundred") return null
        next = start + 2
        val rest = restOfHundred()
        return if (rest == 0L) null else HUNDRED + rest
    }

    /** "nineteen eighty-four" */
    private fun year(): Long? {
        val century = belowHundred()?.takeIf { it in CENTURIES }
        val years = century?.let { belowHundred() }?.takeIf { it >= TEN && word(next) !in SCALES }
        if (century != null && years != null) return century * HUNDRED + years
        next = start
        return null
    }

    private fun withScales(first: Long): String {
        var total = 0L
        var group = first
        var last = Long.MAX_VALUE
        while (true) {
            val name = word(next)
            val scale = THOUSANDS[name]?.takeIf { it < last } ?: break
            next++
            last = scale
            total += group * scale
            group = groupBelow(scale)
            if (group == 0L && total == first * scale && scale > THOUSAND) return "$first $name"
        }
        return (total + group).toString()
    }

    /** What follows a [scale]: nothing if it goes with a scale that is not a smaller one. */
    private fun groupBelow(scale: Long): Long {
        val before = next
        val and = word(next) == "and"
        if (and) next++
        val group = if (and) belowHundred() else belowThousand()
        val following = word(next)
        val another = following == "hundred" || following in THOUSANDS && (and || THOUSANDS.getValue(following!!) >= scale)
        if (group != null && !another) return group
        next = before
        return 0
    }

    private fun belowThousand(): Long? {
        val value = belowHundred() ?: return null
        if (word(next) != "hundred") return value
        next++
        return value * HUNDRED + restOfHundred()
    }

    private fun restOfHundred(): Long {
        val before = next
        val and = word(next) == "and"
        if (and) next++
        val rest = belowHundred()
        // "one hundred and two hundred" are two numbers, "five hundred and twenty thousand" is one.
        val another = word(next) == "hundred" || and && word(next) in THOUSANDS && (rest ?: 0) < TEN
        if (rest != null && !another) return rest
        next = before
        return 0
    }

    private fun belowHundred(): Long? {
        val word = word(next) ?: return null
        TENS[word]?.let { tens ->
            next++
            val unit = UNITS[word(next)] ?: return tens
            next++
            return tens + unit
        }
        return (UNITS[word] ?: TEENS[word])?.also { next++ }
    }

    private fun digitAt(index: Int): Long? = word(index).let { if (it == "zero") 0 else UNITS[it] }

    /** The word at [index] if nothing but a space parts it from the number so far. */
    private fun word(index: Int): String? = words[index]?.takeIf { index == start || words.followsOn(index) }

    private companion object {
        /** Fewer single digits in a row are numbers of their own. */
        const val FEWEST_DIGITS = 3
        const val TEN = 10L
        const val HUNDRED = 100L
        const val THOUSAND = 1_000L
        val CENTURIES = 16L..20L

        val UNITS = listOf("one", "two", "three", "four", "five", "six", "seven", "eight", "nine").numbered { it + 1L }
        val TEENS = listOf(
            "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen",
        ).numbered { it + TEN }
        val TENS = listOf("twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")
            .numbered { (it + 2) * TEN }
        val THOUSANDS = mapOf("thousand" to THOUSAND, "million" to 1_000_000L, "billion" to 1_000_000_000L)
        val SCALES = THOUSANDS.keys + "hundred"

        fun List<String>.numbered(value: (Int) -> Long): Map<String?, Long> =
            withIndex().associate { (index, word) -> word to value(index) }
    }
}
