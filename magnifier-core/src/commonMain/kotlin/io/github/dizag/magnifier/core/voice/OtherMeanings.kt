package io.github.dizag.magnifier.core.voice

/*
 * What is written as an amount and is not one. Each question is about a number and a unit, the unit being the third
 * group.
 */

private val year = 1000L..2099L
private const val FIRST_SURE_YEAR = 1900
private const val WEIGHT_STEP = 50
private const val OLDEST_AGE = 99

private fun after(vararg words: String) = pattern("""(?:^|[\s(])(?:${words.joinToString("|")})\s+$""", anyCase = true)

private val during = after("през")
private val inYear = after("през", "в", "във", "след", "преди")
private val atAge = after("на", "над", "под", "за", "след", "преди")
private val atHour = after("в", "във", "към")
private val atTime = after("в", "във", "през", "след")
private val month = after(*months.toTypedArray())
private val lasting = pattern(
    """(?:^|[\s(])(?:дете|деца|беб|момч|момич|мъж|жена|жени|човек|хора|възраст|срок|гаранц|стаж)\w*""" +
        """(?:\s+(?:на|над|под|до|от|към|около|след|между|и|\d+))*\s+$""",
    anyCase = true,
)
private val laterOrEarlier = pattern("""^\s+по-(?:късно|рано)""")
private val wordNext = pattern("""^\s*[а-я]""")
private val hourAndMinutes = pattern("""\d{1,2}[.,]\d{2}""")

/** "2024 г." and "дете на 4 г." are years. "4 г. сол" is grams, and so is "1500 г. месо": weights are round. */
internal fun isYears(found: Found): Boolean {
    val number = found.quantity.number
    val before = found.before
    return when {
        during.containsMatchIn(before) || month.containsMatchIn(before) -> true
        number in year ->
            number >= FIRST_SURE_YEAR || number % WEIGHT_STEP != 0L || inYear.containsMatchIn(before)
        number > OLDEST_AGE -> false
        lasting.containsMatchIn(before) || laterOrEarlier.containsMatchIn(found.after) -> true
        else -> atAge.containsMatchIn(before) && (found[3].endsWith(".") || !found.isBeforeNoun)
    }
}

/** "в 1 ч." and "14.35 ч." are times of the day, which are said in another way than "1 ч." for how long. */
internal fun isClockTime(found: Found): Boolean =
    atHour.containsMatchIn(found.before) || hourAndMinutes.matches(found[1])

/** "В 5 пак звънна": the word and not a packet. */
internal fun isAgain(found: Found): Boolean = atTime.containsMatchIn(found.before)

private val address = pattern("""(?:№|(?<!\w)(?:стр|страница|бл|вх|ет|ап|ул|бул)(?!\w))[^,;:\n]*$""", anyCase = true)
private val monthNext = pattern("""^\s+(?:${months.joinToString("|")})(?!\w)""")
private val placeBefore = pattern(
    """(?<!\w)(?:стъпка|етап|част|глава|точка|т\.|номер|вариант|рецепта|стая|етаж|вход|блок|група|клас|урок|""" +
        """канал|линия|том|фигура|таблица|размер|тип|степен|ниво|ден|задача|отбор)\s*$""",
    anyCase = true,
)
private val classNext = pattern("""^\s*клас(?!\w)""")
private const val LAST_CLASS = 12
private val afterDash = pattern("""\s[-–—]\s*$""")
private val onlyDigits = pattern("""\d\s?[/\u2044]\s?\d""")

/** "1/2" may be a page, a door or two days: with no unit it is a fraction only before a word or after a dash. */
internal fun isNotFraction(found: Found): Boolean = onlyDigits.matches(found.whole) &&
    (
        address.containsMatchIn(found.before) || monthNext.containsMatchIn(found.after) ||
            !(wordNext.containsMatchIn(found.after) || afterDash.containsMatchIn(found.before))
        )

/** "Стъпка 2": the number says which one it is and not how many there are. */
internal fun isAfterPlace(found: Found): Boolean =
    placeBefore.containsMatchIn(found.before) || address.containsMatchIn(found.before)

/** "Стая 5Г" and "5 Г клас": a large letter is a gram only where it cannot be the letter of a place. */
internal fun isLetterOfPlace(found: Found): Boolean {
    val isJoined = found[1].length + 1 == found.whole.length
    return isYears(found) || isAfterPlace(found) || classNext.containsMatchIn(found.after) ||
        isJoined && found.quantity.number <= LAST_CLASS
}
