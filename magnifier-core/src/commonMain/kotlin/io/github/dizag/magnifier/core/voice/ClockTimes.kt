package io.github.dizag.magnifier.core.voice

private const val HOUR_MARK = "ч."

/** @param named whether the hours and the minutes are named */
private fun clockTime(hours: Long, minutes: Long, named: Boolean): String = buildString {
    append(cardinal(hours, Gender.MASCULINE))
    if (named) append(" часа")
    if (minutes > 0) append(" и ").append(cardinal(minutes, Gender.FEMININE))
    if (named && minutes > 0) append(if (minutes == 1L) " минута" else " минути")
}

/** "14:35" and "14.35 ч.". */
internal val clockTimes = listOf(
    PatternRule("""\b(\d{1,2}):(\d{2})(?:\s?ч\.)?""") { found ->
        val named = found.whole.endsWith(HOUR_MARK)
        clockTime(numberIn(found[1]), numberIn(found[2]), named) + if (named) found.sentenceDot else ""
    },
    PatternRule("""(?<![\w.,])(\d{1,2})[.,](\d{2})(\s?ч\.|\s+час(?:а|ът)\b)""") { found ->
        val hours = numberIn(found[1])
        val minutes = numberIn(found[2])
        val named = found[3].endsWith(HOUR_MARK)
        when {
            hours > 24 || minutes > 59 -> found.whole
            else -> clockTime(hours, minutes, named) + if (named) found.sentenceDot else found[3]
        }
    },
)
