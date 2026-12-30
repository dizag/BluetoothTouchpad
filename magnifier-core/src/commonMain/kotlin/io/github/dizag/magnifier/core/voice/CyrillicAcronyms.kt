package io.github.dizag.magnifier.core.voice

import io.github.dizag.magnifier.core.text.WordList

/** The consonants with which a word can begin. */
private val beginnings = (
    "б бд бл бр в вб вг вгл вгн вгр вд вдл вж вз взр вк вкл вл вм вн вп впл впр вр вс всл всм вст вт втв втр " +
        "вц вч вш г гв гл гм гн гр д дв дж дз дл дн др ж жв жл жр з зв здр зл зм зн зр й к кв кл км кн кр кс л м " +
        "мл мн мр н нр п пл пн пр пс пт пч р с сб сбл сбр св свл свр сг сгл сгр сд сдр ск скв скл скр сл см смр сн " +
        "сп спл спр ср ст стр сф сх схв схр сц сч т тв тл тр ф фл фр х хв хвр хл хр ц цв цр ч чл чр ш шв шк шл шм " +
        "шп щ щр"
    ).split(" ").toSet() + ""

private val vowelRuns = Regex("[$VOWELS]+")

/** Words in Cyrillic capitals: known acronyms by the dictionary, words as words, others by letters. */
internal fun cyrillicAcronyms(acronyms: Map<String, String>, words: WordList): TextRule =
    PatternRule("""(?<![\w+\u0300\u0301])[А-ЯЍ]{2,6}(?![\w+\u0300\u0301])""") { found ->
        val small = found.whole.lowercase()
        acronyms[found.whole]
            ?: small.takeIf { it.length >= 4 && it in words || canBeSaid(it) }
            ?: spelled(found.whole)
    }

private fun canBeSaid(word: String): Boolean {
    if (word.length < 3 || word.none { it.isVowel() }) return false
    val consonants = word.split(vowelRuns)
    return consonants.first() in beginnings &&
        consonants.drop(1).all { it.length <= 2 } &&
        vowelRuns.findAll(word).all { run -> run.value.toSet().size == run.value.length } &&
        !(word.length == 3 && word.first().isVowel() && word.drop(1).none { it.isVowel() })
}
