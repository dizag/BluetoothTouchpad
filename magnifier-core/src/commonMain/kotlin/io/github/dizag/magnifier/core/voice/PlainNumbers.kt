package io.github.dizag.magnifier.core.voice

private val afterOn = pattern("""(?:^|\s)на\s+$""", anyCase = true)

/** What is left of the numbers when those with a meaning of their own are read. */
internal val plainNumbers = listOf(
    PatternRule("""(?<![\w.,])($NUMBER)([.,])(\d+)\b(?![.,]\d)""") { found ->
        val (whole, mark, fraction) = Triple(found[1], found[2], found[3])
        when {
            mark == "." && found.after.startsWith(".") && isDayAndMonth(whole, fraction) &&
                afterOn.containsMatchIn(found.before) -> found.whole
            partsThousands(whole, mark, fraction) -> cardinal(numberIn(whole + fraction))
            else -> withPoint(whole, fraction)
        }
    },
    PatternRule("""(?<![\w.,])($NUMBER)(?![\w])""") { cardinal(numberIn(it[1])) },
)

private fun isDayAndMonth(day: String, month: String) =
    day.length <= 2 && month.length <= 2 && numberIn(day) in 1..31 && numberIn(month) in 1..12
