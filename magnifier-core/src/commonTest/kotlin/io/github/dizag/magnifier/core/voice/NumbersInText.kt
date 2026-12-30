package io.github.dizag.magnifier.core.voice

private const val LAST_IN_WORDS = 9999L
private const val LONGEST = 9
private const val GROUP = 3

private val fractionNames = mapOf(
    "1/2" to listOf("½", "половин", "половина"), "1/4" to listOf("¼", "четвърт"), "3/4" to listOf("¾", "три четвърти"),
    "1/3" to listOf("⅓", "една трета"), "2/3" to listOf("⅔", "две трети"),
    "1/8" to listOf("⅛", "една осма"), "3/8" to listOf("⅜", "три осми"),
    "5/8" to listOf("⅝", "пет осми"), "7/8" to listOf("⅞", "седем осми"),
    "1/5" to listOf("⅕", "една пета"), "2/5" to listOf("⅖", "две пети"),
    "3/5" to listOf("⅗", "три пети"), "4/5" to listOf("⅘", "четири пети"),
    "1/6" to listOf("⅙", "една шеста"), "5/6" to listOf("⅚", "пет шести"),
).flatMap { (value, names) -> names.map { it to listOf(value) } }.toMap()

private val people = listOf("двама", "трима", "четирима", "петима", "шестима")
    .mapIndexed { index, name -> name to listOf("${index + 2}") }.toMap()

private val cardinals = (0..LAST_IN_WORDS)
    .flatMap { number -> Gender.entries.map { cardinal(number, it) to inGroups("$number") } }.toMap()

private val names = cardinals + fractionNames + people
private val token = pattern("""(?<!\d)\d\s?[/\u2044]\s?\d(?!\d)|\d+|[½¼¾⅓⅔⅛⅜⅝⅞⅕⅖⅗⅘⅙⅚]|[а-яА-Я]+|[^\s]""")

/** "1500", "1 500" and "1.500" are the same: the thousands are apart in all of them. "05" is said "zero five". */
private fun inGroups(digits: String): List<String> = when {
    digits.length > GROUP -> digits.reversed().chunked(GROUP).map { it.reversed() }.reversed()
    digits.length == 2 && digits.startsWith("0") -> listOf("0", digits.drop(1))
    else -> listOf(digits)
}

/**
 * All the numbers of a text in their order, in digits or in words, so that a text can be compared with what is said.
 * The longest name at a place counts: "двайсет и един" is 21.
 */
internal fun numbersInText(text: String): List<String> {
    val tokens = token.findAll(text).map { it.value.lowercase() }.toList()
    var at = 0
    return buildList {
        while (at < tokens.size) {
            val length = (minOf(LONGEST, tokens.size - at) downTo 1)
                .firstOrNull { tokens.subList(at, at + it).joinToString(" ") in names }
            val word = tokens[at]
            when {
                length != null -> addAll(names.getValue(tokens.subList(at, at + length).joinToString(" ")))
                word.all { it.isDigit() } -> addAll(inGroups(word))
                word.first().isDigit() -> add(word.filterNot { it.isSpace() })
            }
            at += length ?: 1
        }
    }
}
