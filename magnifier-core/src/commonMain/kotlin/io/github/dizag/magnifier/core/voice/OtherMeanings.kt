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
private val inPlace = pattern("""^\s+(?:от|в|във)(?!\w)""")
private val month = after(*months.toTypedArray())
private const val WHO_OR_WHAT = """(?:^|[\s(])(?:дете|деца|беб|момч|момич|мъж|жена|жени|човек|хора|възраст|срок|""" +
    """гаранц|стаж)\w*"""
private val lasting = pattern("""$WHO_OR_WHAT[ \u00A0]$UP_TO_HERE""", anyCase = true)
private val lastingUpTo = pattern(
    WHO_OR_WHAT + """(?:[ \u00A0]+(?:на|над|под|до|от|към|около|след|между|и|\d+))+[ \u00A0]$UP_TO_HERE""",
    anyCase = true,
)
private val laterOrEarlier = pattern("""^\s+по-(?:късно|рано)""")
private val wordNext = pattern("""^\s*[а-я]""")
private val spoonNext = pattern("""^\s*(?:лъж|чаш)""")
private val hourAndMinutes = pattern("""\d{1,2}[.,]\d{2}""")

private val nextWord = pattern("""^\s*([а-я]+)""")
private val asked = pattern("""(?:ете|йте)\s+$""", anyCase = true)

/** Words that often come after a year or an age. Any other may be a product. */
private val notProducts = smallWords + setOf(
    "а", "без", "бе", "беше", "била", "били", "било", "бил", "време", "да", "е", "живее", "замина", "затвор", "има",
    "когато", "може", "назад", "насам", "не", "но", "опит", "пак", "пие", "по", "почина", "преди", "работи", "са", "се",
    "си", "след", "стаж", "стана", "тръгва", "умря", "ходи", "че", "ще", "яде",
)

private fun isBeforeProduct(found: Found): Boolean =
    nextWord.find(found.after)?.let { it.groupValues[1] !in notProducts } ?: false

/** "2024 г." and "дете на 4 г." are years. "4 г. сол" is grams, and so is "2000 г. домати". */
internal fun isYears(found: Found): Boolean {
    val before = found.before
    return when {
        during.containsMatchIn(before) || month.containsMatchIn(before) -> true
        found.quantity.number in year -> isYear(found)
        found.quantity.number > OLDEST_AGE -> false
        lastingUpTo.containsMatchIn(before) || laterOrEarlier.containsMatchIn(found.after) -> true
        else -> (lasting.containsMatchIn(before) || atAge.containsMatchIn(before)) && !isBeforeProduct(found)
    }
}

/** Weights are round. A number that is not, or a late one, is a year unless a product or an order says otherwise. */
private fun isYear(found: Found): Boolean {
    val number = found.quantity.number
    val isRound = number % WEIGHT_STEP == 0L
    val isLate = number >= FIRST_SURE_YEAR
    return when {
        inYear.containsMatchIn(found.before) -> true
        isBeforeProduct(found) -> isLate && !isRound && found[3].endsWith(".")
        isRound && asked.containsMatchIn(found.before) -> false
        else -> isLate || !isRound || inPlace.containsMatchIn(found.after)
    }
}

/** "в 1 ч." and "14.35 ч." are times of the day, which are said in another way than "1 ч." for how long. */
private fun isClockTime(found: Found): Boolean =
    atHour.containsMatchIn(found.before) || hourAndMinutes.matches(found[1])

/** "2 ч лъжици" is not hours either. */
internal fun isNotHours(found: Found): Boolean = isClockTime(found) || spoonNext.containsMatchIn(found.after)

/** "В 5 пак звънна": the word and not a packet. */
internal fun isAgain(found: Found): Boolean = atTime.containsMatchIn(found.before)

private const val ADDRESS = "стр|страница|бл|вх|ет|ап|ул|бул"
private val address = pattern("""(?:№|(?<!\w)(?:$ADDRESS)(?!\w))[^,;:\n]*$""", anyCase = true)
private val monthNext = pattern("""^\s+(?:${months.joinToString("|")})(?!\w)""")
private val placeBefore = pattern(
    """(?:№|(?<!\w)(?:(?:$ADDRESS|т)\.?|стъпка|етап|част|глава|точка|номер|вариант|рецепта|стая|етаж|вход|""" +
        """блок|група|клас|урок|канал|линия|том|фигура|таблица|размер|тип|степен|ниво|ден|задача|отбор))$UP_TO_HERE""",
    anyCase = true,
)
private val classNext = pattern("""^\s*клас(?!\w)""")
private const val LAST_CLASS = 12
private val afterDash = pattern("""\s[-–—]\s*$""")
private val onlyDigits = pattern("""(?:\d+[-–])?\d\s?[/\u2044]\s?\d""")

/** "1/2" may be a page, a door or two days: with no unit it is a fraction only before a word or after a dash. */
internal fun isNotFraction(found: Found): Boolean = onlyDigits.matches(found.whole) &&
    (
        address.containsMatchIn(found.before) || monthNext.containsMatchIn(found.after) ||
            classNext.containsMatchIn(found.after) ||
            !(wordNext.containsMatchIn(found.after) || afterDash.containsMatchIn(found.before))
        )

/** "Стъпка 2": the number says which one it is and not how many there are. */
internal fun isNumberOfPlace(found: Found): Boolean = placeBefore.containsMatchIn(found.before)

/** Whether it is such a number or comes after one in an address: "бл. 5, ап. 2". */
internal fun isAfterPlace(found: Found): Boolean = isNumberOfPlace(found) || address.containsMatchIn(found.before)

/** "Стая 5Г" and "5 Г клас": a large letter is a gram only where it cannot be the letter of a place. */
internal fun isLetterOfPlace(found: Found): Boolean {
    val isJoined = found[1].length + 1 == found.whole.length
    return isYears(found) || isAfterPlace(found) || classNext.containsMatchIn(found.after) ||
        isJoined && found.quantity.number <= LAST_CLASS
}
