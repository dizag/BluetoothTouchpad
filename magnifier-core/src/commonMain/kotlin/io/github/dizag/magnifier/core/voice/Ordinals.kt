package io.github.dizag.magnifier.core.voice

/** @property round the end after a whole hundred or thousand */
internal enum class OrdinalForm(val end: String, val round: String) {
    MASCULINE("и", "ен"),
    FEMININE("а", "на"),
    NEUTER("о", "но"),
    PLURAL("и", "ни"),
}

private val unitStems = listOf("", "първ", "втор", "трет", "четвърт", "пет", "шест", "седм", "осм", "девет")
private val hundredStems = listOf(
    "", "стот", "двестот", "тристот", "четиристот", "петстот", "шестстот", "седемстот", "осемстот", "деветстот",
)

/** The tens in full: an ending is not put on the short forms of [tens]. */
private val fullTens =
    listOf("", "", "двайсет", "трийсет", "четиридесет", "петдесет", "шейсет", "седемдесет", "осемдесет", "деветдесет")

/** A teen before an ending: единайсет, but единайсти. */
internal fun teenStem(teen: String): String = teen.removeSuffix("ет") + "т"

internal fun ordinal(number: Long, form: OrdinalForm): String {
    if (number !in 1..9999) return cardinal(number)
    val (thousand, hundred, ten, unit) = number.toString().padStart(4, '0').map { it.digitToInt() }
    val thousandName = if (thousand == 1) "" else digitName(thousand, Gender.FEMININE)
    if (hundred + ten + unit == 0) return "${thousandName}хиляд${form.round}"
    return withAnd(
        buildList {
            if (thousand > 0) add(if (thousand == 1) "хиляда" else "$thousandName хиляди")
            if (ten + unit == 0) {
                add(hundredStems[hundred] + form.round)
                return@buildList
            }
            if (hundred > 0) add(hundreds[hundred])
            when {
                ten == 1 -> add((if (unit == 0) teens[0] else teenStem(teens[unit])) + form.end)
                unit == 0 -> add(fullTens[ten] + form.end)
                else -> {
                    if (ten > 0) add(tens[ten])
                    add(unitStems[unit] + form.end)
                }
            }
        },
    )
}

/** Tens and hundreds before an ending, as in "80-те": the short forms are written in full. */
internal fun fullForm(number: Long): String {
    val name = cardinal(number)
    if (name.endsWith(HUNDREDS_APART)) {
        val count = name.removeSuffix(HUNDREDS_APART)
        return (if (count.endsWith(SHORT_FOUR)) count.removeSuffix(SHORT_FOUR) + digitName(4) else count) + "стотин"
    }
    val ten = tens.indices.firstOrNull { tens[it].isNotEmpty() && name.endsWith(tens[it]) } ?: return name
    return name.removeSuffix(tens[ten]) + fullTens[ten]
}

private const val HUNDREDS_APART = " стотин"
private const val SHORT_FOUR = "четри"
