package io.github.dizag.magnifier.core.voice

private val signNames = listOf(
    "многоточие" to "…", "точка" to ".", "запетая" to ",", "двоеточие" to ":", "точка и запетая" to ";",
    "удивителна" to "!", "въпросителна" to "?", "тире" to "-–—", "отваряща скоба" to "(", "затваряща скоба" to ")",
    "отваряща квадратна скоба" to "[", "затваряща квадратна скоба" to "]", "отваряща фигурна скоба" to "{",
    "затваряща фигурна скоба" to "}", "кавички" to "\"„“”«»", "апостроф" to "'", "наклонена черта" to "/",
    "обратна наклонена черта" to "\\", "вертикална черта" to "|", "звездичка" to "*", "амперсанд" to "&",
    "процент" to "%", "плюс" to "+", "равно" to "=", "диез" to "#", "кльомба" to "@", "долна черта" to "_",
    "тилда" to "~", "долар" to "$", "евро" to "€", "по-малко" to "<", "по-голямо" to ">", "параграф" to "§",
    "номер" to "№", "градус" to "°",
).flatMap { (name, signs) -> signs.map { it to name } }.toMap()

private val letterOrDigit = pattern("""[\p{L}\p{N}]""")
private val aroundLetter = ".,!?…:;\"'„“”«»()[] ".toCharArray()

/** A text that is only signs or only one letter has no sound of its own: the signs or the letter are named. */
internal object LoneText {
    /** The names, or null for any other text. */
    fun read(text: String): String? {
        if (letterOrDigit.containsMatchIn(text)) {
            return text.trim { it.isSpace() }.trim(*aroundLetter).singleOrNull()?.let { letterName(it.uppercaseChar()) }
        }
        return text.replace("...", "…").mapNotNull(signNames::get).joinToString(" ").ifEmpty { null }
    }
}
