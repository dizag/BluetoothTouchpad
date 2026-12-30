package io.github.dizag.magnifier.core.voice

private val formOfEnding = listOf(
    OrdinalForm.FEMININE to listOf("ра", "та", "ва", "ма", "а", "на"),
    OrdinalForm.NEUTER to listOf("во", "то", "мо", "ро", "о", "но"),
    OrdinalForm.PLURAL to listOf("ни", "ния", "ният"),
).flatMap { (form, endings) -> endings.map { it to form } }.toMap()

private val articles = mapOf("ия" to "я", "я" to "я", "ния" to "я", "ият" to "ят", "ят" to "ят", "ният" to "ят")

/** Numbers with the end of an ordinal: "5-ти", "21-ви", "15-ия". */
internal val numeralEndings = PatternRule(
    """\b(\d+)-(ният|ния|ти|ви|ри|ми|ия|ият|я|ят|ра|та|ва|ма|во|то|мо|ро|ен|на|но|ни|и|а|о)\b""",
) { found ->
    val form = formOfEnding[found[2]] ?: OrdinalForm.MASCULINE
    ordinal(numberIn(found[1]), form) + articles[found[2]].orEmpty()
}
