package io.github.dizag.magnifier.core.voice

/**
 * A unit of the recipes.
 *
 * @param spellings a dot inside may have spaces around it, the last dot may be left out. Large letters are read too,
 * but not in a unit of one letter. A noun in full has only small or only large letters: "1 ч. Лъжица" is an hour
 * @property isReadAlone whether it is a unit with no number before it as well
 * @property mayBeginLine whether a line may begin with it, so that a number before the line is not its own
 * @property isOther whether in this place it is not the unit but something else written in the same way
 */
internal class KitchenUnit(
    val name: UnitName,
    private vararg val spellings: String,
    val isReadAlone: Boolean = false,
    val mayBeginLine: Boolean = isReadAlone,
    val isOther: (Found) -> Boolean = { false },
) {
    /** The unit after a number, in a pattern. */
    val afterNumber: String get() = spellings.joinToString("|") { spelling ->
        val hasOneLetter = spelling.count { it.isLetter() } == 1
        val noun = spelling.substringAfterLast(".").takeIf { it != spelling && it.length > 1 }.orEmpty()
        letters(spelling.removeSuffix(".").removeSuffix(noun)) { if (hasOneLetter) "$it" else inBothCases(it) } +
            (if (noun.isEmpty()) "" else "(?:$noun|${noun.uppercase()})") +
            if (spelling.endsWith(".")) END else END_OF_NAME
    }

    /** The unit by itself, in a pattern. One with a single dot needs it, and no name may follow: "вр. Ботев". */
    val alone: String get() = spellings.joinToString("|", "(?:", """)(?!$SAME_LINE[А-ЯA-Z])""") { spelling ->
        val first = spelling.first()
        inBothCases(first) + letters(spelling.removeSuffix(".").drop(1)) { "$it" } + when {
            !spelling.endsWith(".") -> END_OF_NAME
            spelling.count { it == '.' } > 1 -> END
            else -> DOT
        }
    }
}

private const val DOT = """$SAME_LINE\.(?!\.)"""

/** The end of a unit that has no dot. */
internal const val END_OF_NAME = """(?!\w|-[а-яА-Яa-zA-Z])"""
private const val END = "(?:$DOT|$END_OF_NAME)"

private fun inBothCases(letter: Char) = "[${letter.lowercase()}${letter.uppercase()}]"

private fun letters(spelling: String, letter: (Char) -> String): String =
    spelling.map {
        when (it) {
            '.' -> """$SAME_LINE\.$SAME_LINE"""
            '°' -> """°[ \u00A0]?"""
            else -> letter(it)
        }
    }.joinToString("")

private val gram = unitNames.getValue("гр")

/** Those in which only the first word is short: "ч. лъжица". */
private fun spoons(vararg short: String) = halfInFull(short, "лъжица", "лъжици", "лъжичка", "лъжички")

private fun cups(vararg short: String) = halfInFull(short, "чаша", "чаши")

private fun halfInFull(short: Array<out String>, vararg nouns: String): Array<String> =
    short.flatMap { first -> nouns.map { "$first.$it" } }.toTypedArray()

/** The units that the other rules do not know or take for something else. */
internal val kitchenUnits = listOf(
    KitchenUnit(feminine("супена лъжица", "супени лъжици"), "с.л.", "суп.л.", *spoons("с", "суп"), isReadAlone = true),
    KitchenUnit(feminine("чаена лъжица", "чаени лъжици"), "ч.л.", *spoons("ч"), isReadAlone = true),
    KitchenUnit(feminine("чаена чаша", "чаени чаши"), "ч.ч.", *cups("ч"), isReadAlone = true),
    KitchenUnit(feminine("кафена чаша", "кафени чаши"), "к.ч.", *cups("к"), isReadAlone = true),
    KitchenUnit(masculine("брой", "броя"), "бр.", isReadAlone = true),
    KitchenUnit(feminine("връзка", "връзки"), "вр.", isReadAlone = true),
    KitchenUnit(feminine("скилидка", "скилидки"), "ск.", isReadAlone = true),
    KitchenUnit(feminine("щипка", "щипки"), "щ.", isReadAlone = true),
    KitchenUnit(masculine("пакет", "пакета"), "пак.", mayBeginLine = true, isOther = ::isAgain),
    KitchenUnit(gram, "г.", isOther = ::isYears),
    KitchenUnit(gram, "Г.", isOther = ::isLetterOfPlace),
    KitchenUnit(gram, "g.", "гр."),
    KitchenUnit(unitNames.getValue("кг"), "kg.", "кг"),
    KitchenUnit(unitNames.getValue("мл"), "ml.", "мл"),
    KitchenUnit(unitNames.getValue("л"), "l.", "L.", "Л"),
    KitchenUnit(masculine("децилитър", "децилитра"), "dl.", "дл."),
    KitchenUnit(masculine("сантилитър", "сантилитра"), "cl."),
    KitchenUnit(unitNames.getValue("°C"), "°С", "°C"),
    KitchenUnit(unitNames.getValue("мин."), "мин."),
    KitchenUnit(unitNames.getValue("сек."), "сек."),
    KitchenUnit(masculine("час", "часа"), "ч.", mayBeginLine = true, isOther = ::isNotHours),
)
