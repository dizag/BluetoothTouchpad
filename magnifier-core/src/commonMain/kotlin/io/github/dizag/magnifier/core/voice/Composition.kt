package io.github.dizag.magnifier.core.voice

/** A mark over or under a letter: each of [letters] is the letter at the same place of [bases] with it. */
private class Accent(val mark: Char, val letters: String, val bases: String)

/** The Cyrillic letters with marks and the Latin ones up to U+024F. Common Kotlin does not know them. */
private val accents = listOf(
    Accent('\u0300', "ÀÈÌÒÙàèìòùǛǜǸǹЀЍѐѝ", "AEIOUaeiouÜüNnЕИеи"),
    Accent('\u0301', "ÁÉÍÓÚÝáéíóúýĆćĹĺŃńŔŕŚśŹźǗǘǴǵǺǻǼǽǾǿЃЌѓќ", "AEIOUYaeiouyCcLlNnRrSsZzÜüGgÅåÆæØøГКгк"),
    Accent('\u0302', "ÂÊÎÔÛâêîôûĈĉĜĝĤĥĴĵŜŝŴŵŶŷ", "AEIOUaeiouCcGgHhJjSsWwYy"),
    Accent('\u0303', "ÃÑÕãñõĨĩŨũ", "ANOanoIiUu"),
    Accent('\u0304', "ĀāĒēĪīŌōŪūǕǖǞǟǠǡǢǣǬǭȪȫȬȭȰȱȲȳӢӣӮӯ", "AaEeIiOoUuÜüÄäȦȧÆæǪǫÖöÕõȮȯYyИиУу"),
    Accent('\u0306', "ĂăĔĕĞğĬĭŎŏŬŭЎЙйўӁӂӐӑӖӗ", "AaEeGgIiOoUuУИиуЖжАаЕе"),
    Accent('\u0307', "ĊċĖėĠġİŻżȦȧȮȯ", "CcEeGgIZzAaOo"),
    Accent('\u0308', "ÄËÏÖÜäëïöüÿŸЁЇёїӒӓӚӛӜӝӞӟӤӥӦӧӪӫӬӭӰӱӴӵӸӹ", "AEIOUaeiouyYЕІеіАаӘәЖжЗзИиОоӨөЭэУуЧчЫы"),
    Accent('\u030A', "ÅåŮů", "AaUu"),
    Accent('\u030B', "ŐőŰűӲӳ", "OoUuУу"),
    Accent('\u030C', "ČčĎďĚěĽľŇňŘřŠšŤťŽžǍǎǏǐǑǒǓǔǙǚǦǧǨǩǮǯǰȞȟ", "CcDdEeLlNnRrSsTtZzAaIiOoUuÜüGgKkƷʒjHh"),
    Accent('\u030F', "ȀȁȄȅȈȉȌȍȐȑȔȕѶѷ", "AaEeIiOoRrUuѴѵ"),
    Accent('\u0311', "ȂȃȆȇȊȋȎȏȒȓȖȗ", "AaEeIiOoRrUu"),
    Accent('\u031B', "ƠơƯư", "OoUu"),
    Accent('\u0326', "ȘșȚț", "SsTt"),
    Accent('\u0327', "ÇçĢģĶķĻļŅņŖŗŞşŢţȨȩ", "CcGgKkLlNnRrSsTtEe"),
    Accent('\u0328', "ĄąĘęĮįŲųǪǫ", "AaEeIiUuOo"),
)

private val parts = accents.flatMap { accent ->
    accent.letters.zip(accent.bases) { letter, base -> letter to "$base${accent.mark}" }
}.toMap()

private val letters = parts.entries.associate { (letter, parts) -> parts to letter }

/** Writes a letter and the marks after it as one character where there is such a character. */
internal fun composed(text: String): String = buildString {
    for (character in text) {
        val whole = lastOrNull()?.let { letters["$it$character"] }
        if (whole == null) append(character) else set(length - 1, whole)
    }
}

/** Writes the marks of the letters as characters of their own. */
internal fun decomposed(text: String): String = buildString {
    for (character in text) {
        val pair = parts[character]
        if (pair == null) append(character) else append(decomposed(pair.take(1))).append(pair.last())
    }
}
