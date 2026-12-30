package io.github.dizag.magnifier.core.voice

import io.github.dizag.magnifier.core.text.isCyrillic

private val wordOrPlus = pattern("""[\w+]""")

/** "+" and "`" before a vowel are marks of stress. Any other plus is a sign, but not inside a Bulgarian word. */
private val pluses = PatternRule("""\+""") { found ->
    val before = found.before.lastOrNull()
    val after = found.after.firstOrNull()
    val afterForeign = before != null && !before.isCyrillic() && wordOrPlus.matches(before.toString())
    when {
        after != null && after.isVowel() && !afterForeign -> "+"
        before?.isCyrillic() == true || after?.isCyrillic() == true -> ""
        else -> " плюс "
    }
}

internal val signs = listOf(
    PatternRule("`(?=[$VOWELS${VOWELS.uppercase()}])") { "+" },
    pluses,
    PatternRule("""\s*=\s*""") { " равно " },
    PatternRule("""\s*@\s*""") { " кльомба " },
    PatternRule("#") { " диез " },
)
