package io.github.dizag.magnifier.core.voice

private val bulgarian = mapOf(
    'ы' to "и", 'э' to "е", 'ў' to "у", 'і' to "и", 'ї' to "и", 'є' to "е", 'ґ' to "г", 'ј' to "й", 'љ' to "ль",
    'њ' to "нь", 'ћ' to "ч", 'ђ' to "дж", 'џ' to "дж", 'ѓ' to "г", 'ќ' to "к", 'ѕ' to "дз", 'ѣ' to "е", 'ѫ' to "ъ",
    'ѭ' to "я", 'ѧ' to "е", 'ѩ' to "е", 'ѳ' to "ф", 'ѵ' to "и", 'ѡ' to "о", 'ѯ' to "кс", 'ѱ' to "пс",
)
private const val CONSONANTS = "бвгджзклмнпрстфхцчшщ"

/** Letters of other Cyrillic alphabets are written with the Bulgarian ones. Those without a match are left out. */
internal val foreignLetters = PatternRule(
    """[\u0401-\u040C\u040E\u040F\u042B\u042D\u044B\u044D\u0451-\u045C\u045E-\u04FF]""",
) { found ->
    val letter = found.whole.single()
    val small = letter.lowercaseChar()
    val before = found.before.lastOrNull()
    val after = found.after.firstOrNull()
    val said = when {
        small != 'ё' -> bulgarian[small].orEmpty()
        before != null && before.lowercaseChar() in CONSONANTS -> "ьо"
        else -> "йо"
    }
    when {
        letter == small -> said
        after?.isUpperCase() == true || before?.isUpperCase() == true && after?.isLetter() != true -> said.uppercase()
        else -> said.replaceFirstChar { it.uppercaseChar() }
    }
}
