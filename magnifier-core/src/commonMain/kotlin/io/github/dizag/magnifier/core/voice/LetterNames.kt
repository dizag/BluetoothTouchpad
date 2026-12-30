package io.github.dizag.magnifier.core.voice

private val bulgarianNames = mapOf(
    'А' to "а", 'Б' to "бе", 'В' to "ве", 'Г' to "ге", 'Д' to "де", 'Е' to "е", 'Ж' to "же", 'З' to "зе", 'И' to "и",
    'Й' to "й", 'К' to "ка", 'Л' to "ле", 'М' to "ме", 'Н' to "не", 'О' to "о", 'П' to "пе", 'Р' to "ре", 'С' to "се",
    'Т' to "те", 'У' to "у", 'Ф' to "фе", 'Х' to "ха", 'Ц' to "це", 'Ч' to "че", 'Ш' to "ше", 'Щ' to "ще", 'Ъ' to "ъ",
    'Ю' to "ю", 'Я' to "я",
)

private val latinNames = mapOf(
    'A' to "ей", 'B' to "би", 'C' to "си", 'D' to "ди", 'E' to "и", 'F' to "еф", 'G' to "джи", 'H' to "ейч",
    'I' to "ай", 'J' to "джей", 'K' to "кей", 'L' to "ел", 'M' to "ем", 'N' to "ен", 'O' to "о", 'P' to "пи",
    'Q' to "кю", 'R' to "ар", 'S' to "ес", 'T' to "ти", 'U' to "ю", 'V' to "ви", 'W' to "да${GRAVE}бълю", 'X' to "екс",
    'Y' to "уа${GRAVE}й", 'Z' to "зет",
)

/** The name of a capital letter of either alphabet. */
internal fun letterName(letter: Char): String? = bulgarianNames[letter] ?: latinNames[letter]

/** Says capitals letter by letter. The last one is stressed, unless a number comes after the letters. */
internal fun spelled(word: String): String {
    val letters = word.takeWhile { it.isLetter() }
    val names = letters.map { letterName(it) ?: it.lowercase() }
    val number = word.drop(letters.length)
    val end = if (number.isEmpty()) {
        listOf(stressedAtEnd(names.last()))
    } else {
        listOf(names.last(), cardinal(numberIn(number), Gender.MASCULINE))
    }
    return (names.dropLast(1) + end).joinToString(" ")
}

private fun stressedAtEnd(name: String): String {
    val vowels = name.count { it.isVowel() }
    return if (vowels == 0 || GRAVE in name) name else stressed(name, vowels - 1)
}
