package io.github.dizag.magnifier.core.voice

/*
 * What is written as an amount and is not one. Each question is about a number and a unit, the unit being the third
 * group.
 */

private val year = 1000L..2099L
private const val FIRST_SURE_YEAR = 1900
private const val WEIGHT_STEP = 50L
private const val LARGE_WEIGHT_STEP = 100L
private const val OLDEST_AGE = 99

private fun after(vararg words: String) = pattern("""(?:^|[\s(])(?:${words.joinToString("|")})\s+$""", anyCase = true)

private val during = after("през", "след", "преди")
private val inYear = after("в", "във")
private val atAge = after("на", "над", "под", "за", "след", "преди")
private val atHour = after("в", "във", "към")
private val atTime = after("в", "във", "през", "след")
private val inCity = pattern("""^[ \u00A0]+(?:в|във)[ \u00A0]+[А-Я]""")

/** Meat is "от 2000 г." too, and that is how much it weighs. */
private val fromYear = pattern("""(?:^|\n|(?<!\w)(?:вино|рецепта)[ \u00A0])от[ \u00A0]$UP_TO_HERE""", anyCase = true)
private val month = pattern("""(?:^|[\s(])(?:${months.joinToString("|")})[ \u00A0]$UP_TO_HERE""", anyCase = true)
private const val FOUNDED = """(?<!\w)(?:роден|основан|създад|постро|открит|издад|издан)"""
private val foundedBefore = pattern("""$FOUNDED\w*[ \u00A0]$UP_TO_HERE""", anyCase = true)
private val yearInLine = pattern("""$FOUNDED|(?<!\w)(?:реколт|годин)""", anyCase = true)
private const val WHO_OR_WHAT = """(?:^|[\s(])(?:дете|деца|беб|момч|момич|мъж|жена|жени|човек|хора|възраст|срок|""" +
    """гаранц|стаж)\w*"""
private val lasting = pattern("""$WHO_OR_WHAT[ \u00A0]$UP_TO_HERE""", anyCase = true)
private val lastingUpTo = pattern(
    WHO_OR_WHAT + """(?:[ \u00A0]+(?:на|над|под|до|от|към|около|след|между|и|\d+))+[ \u00A0]$UP_TO_HERE""",
    anyCase = true,
)
private val laterOrEarlier = pattern("""^\s+по-(?:късно|рано)""")
private val wordNext = pattern("""^\s*[а-я]""")
private val spoonNext = pattern("""^$SAME_LINE(?:лъж|чаш)""")
private val hourAndMinutes = pattern("""\d{1,2}[.,]\d{2}""")

private val nextWord = pattern("""^$SAME_LINE([а-я]+)""")
private val asked = pattern("""(?:ете|йте)\s+$""", anyCase = true)

private val afterYear = setOf(
    "а", "бе", "беше", "била", "били", "било", "бил", "време", "да", "е", "живее", "замина", "затвор", "има", "когато",
    "може", "назад", "насам", "не", "но", "опит", "пак", "пие", "почина", "преди", "работи", "са", "се", "си", "след",
    "стаж", "стана", "тръгва", "умря", "ходи", "че", "ще", "яде",
)

/** Words that often come after a year, an age or a weight. Any other may be a product. */
private val notProducts = smallWords + afterYear + setOf("без", "по")

private fun Found.nextWord(): String? = nextWord.find(after)?.groupValues?.get(1)

private fun isBeforeProduct(found: Found): Boolean = found.nextWord().let { it != null && it !in notProducts }

/** Whether something in the line of the number is said of years and not of weights. */
private fun isYearInLine(found: Found): Boolean {
    val line = found.before.substringAfterLast('\n') + found.whole + found.after.substringBefore('\n')
    return yearInLine.containsMatchIn(line) || fromYear.containsMatchIn(found.before) ||
        inCity.containsMatchIn(found.after) || found.nextWord() in afterYear
}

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

/** Weights are round and often have no dot. Another number, or a late one, is a year unless a product follows. */
private fun isYear(found: Found): Boolean {
    val numbers = found.quantity.wholes
    val isRound = numbers.all { it % WEIGHT_STEP == 0L }
    val isLate = numbers.last() >= FIRST_SURE_YEAR
    val isIn = inYear.containsMatchIn(found.before)
    return when {
        !found[3].endsWith(".") -> isIn && !isRound && !isBeforeProduct(found)
        isIn -> isLate || !isRound || !isBeforeProduct(found)
        isBeforeProduct(found) -> isLate && !isRound
        !isRound -> true
        asked.containsMatchIn(found.before) -> false
        isLate -> numbers.any { it % LARGE_WEIGHT_STEP != 0L } || isYearInLine(found)
        else -> foundedBefore.containsMatchIn(found.before) || inCity.containsMatchIn(found.after)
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
private val address = pattern("""(?:№|(?<!\w)(?:$ADDRESS)(?!\w))[^,;:\n]*$HERE""", anyCase = true)
private val monthNext = pattern("""^\s+(?:${months.joinToString("|")})(?!\w)""", anyCase = true)
private val placeBefore = pattern(
    """(?:№|(?<!\w)(?:(?:$ADDRESS|т)\.?|стъпка|етап|част|глава|точка|номер|вариант|рецепта|стая|етаж|вход|""" +
        """блок|група|клас|урок|канал|линия|том|фигура|таблица|размер|тип|степен|ниво|ден|дата|""" +
        """снимка|задача|отбор))$UP_TO_HERE""",
    anyCase = true,
)
private val classNext = pattern("""^\s*клас(?!\w)""")
private const val LAST_CLASS = 12
private val afterDash = pattern("""\s[-–—]\s*$""")
private val onlyDigits = pattern("""(?:\d+[-–])?\d$SAME_LINE[/\u2044]$SAME_LINE\d""")
private val partOfProduct = pattern("""1[/\u2044][2348]|2[/\u2044]3|3[/\u2044]4""")
private val nameNext = pattern("""^$SAME_LINE[А-Я]""")
private val wordBefore = pattern("""([а-яА-Я]+)$UP_TO_HERE""")
private val addedToAmount = pattern("""[а-я]\.?[ \u00A0]и$UP_TO_HERE""")

/** "1/2 Лимон", "Лимон 1/2" and "1 с.л. и 1/2". After a small word, as in "от 1/2", it may be a date. */
private fun isPartOfProduct(found: Found): Boolean {
    if (!partOfProduct.matches(found.whole) || isNumberOfPlace(found)) return false
    val before = wordBefore.find(found.before)?.groupValues?.get(1)?.lowercase()
    return nameNext.containsMatchIn(found.after) || addedToAmount.containsMatchIn(found.before) ||
        before != null && before !in smallWords && !during.containsMatchIn(found.before)
}

/**
 * "1/2" may be a page, a door or two days: with no unit it is a fraction only before a word, after a dash or next to
 * the name of a product.
 */
internal fun isNotFraction(found: Found): Boolean = onlyDigits.matches(found.whole) &&
    (
        address.containsMatchIn(found.before) || monthNext.containsMatchIn(found.after) ||
            classNext.containsMatchIn(found.after) ||
            !(wordNext.containsMatchIn(found.after) || afterDash.containsMatchIn(found.before) ||
                isPartOfProduct(found))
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
