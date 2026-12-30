package io.github.dizag.magnifier.core.voice

private val fullTeens = teens.drop(1).associateBy { it.replace("найсет", "надесет") }
private val endings = listOf("и", "а", "о", "ия", "ият", "ата", "ото", "ите")

/** How numerals written in words are said: the short forms of the numbers in place of the full ones. */
private val shortForms: Map<String, String> = buildMap {
    putAll(fullTeens)
    for ((full, short) in fullTeens) {
        for (ending in endings) {
            val said = teenStem(short) + ending
            put(full + ending, said)
            put(short + ending, said)
        }
    }
    put("двадесет", tens[2])
    put("тридесет", tens[3])
    put("четиридесет", tens[4])
    put("петдесет", tens[5])
    put("шестдесет", tens[6])
    put("деветдесет", tens[9])
    for (count in 4..9) put("${digitName(count)}стотин", hundreds[count])
}

internal val spokenNumerals = PatternRule("""\w+""") { found ->
    val word = found.whole
    val short = shortForms[word.lowercase()]
    when {
        short == null -> word
        word == word.uppercase() -> short.uppercase()
        word.first().isUpperCase() -> short.replaceFirstChar { it.uppercaseChar() }
        else -> short
    }
}
