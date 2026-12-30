package io.github.dizag.magnifier.core.voice

internal enum class Gender(val one: String, val two: String) {
    MASCULINE("един", "два"),
    FEMININE("една", "две"),
    NEUTER("едно", "две"),
}

private class Scale(val size: Long, val one: String, val many: String, val gender: Gender)

private val scales = listOf(
    Scale(1_000_000_000, "един милиард", "милиарда", Gender.MASCULINE),
    Scale(1_000_000, "един милион", "милиона", Gender.MASCULINE),
    Scale(1_000, "хиляда", "хиляди", Gender.FEMININE),
)

/** The first number that has no name here. */
internal const val TOO_LARGE_NUMBER = 1_000_000_000_000

private val digitNames = listOf("нула", "", "", "три", "четири", "пет", "шест", "седем", "осем", "девет")
internal val teens = listOf(
    "десет", "единайсет", "дванайсет", "тринайсет", "четиринайсет",
    "петнайсет", "шестнайсет", "седемнайсет", "осемнайсет", "деветнайсет",
)
internal val tens =
    listOf("", "", "двайсет", "трийсет", "четирсет", "педесет", "шейсет", "седемдесет", "осемдесет", "деведесет")
internal val hundreds = listOf(
    "", "сто", "двеста", "триста", "четри стотин",
    "пет стотин", "шест стотин", "седем стотин", "осем стотин", "девет стотин",
)

internal fun digitName(digit: Int, gender: Gender = Gender.NEUTER): String = when (digit) {
    1 -> gender.one
    2 -> gender.two
    else -> digitNames[digit]
}

/** @throws IllegalArgumentException from [TOO_LARGE_NUMBER] on, as in the original */
internal fun cardinal(number: Long, gender: Gender = Gender.NEUTER): String {
    require(number < TOO_LARGE_NUMBER) { "a number has no name" }
    if (number == 0L) return digitName(0)
    val groups = scales.mapNotNull { scale ->
        when (val count = (number / scale.size % 1000).toInt()) {
            0 -> null
            1 -> scale.one
            else -> "${withAnd(below1000(count, scale.gender))} ${scale.many}"
        }
    }
    val rest = below1000((number % 1000).toInt(), gender)
    return when {
        rest.isEmpty() && groups.size > 1 && " и " in groups.last() -> groups.joinToString(" ")
        groups.isNotEmpty() && rest.size > 1 -> (groups + withAnd(rest)).joinToString(" ")
        else -> withAnd(groups + rest)
    }
}

private fun below1000(number: Int, gender: Gender): List<String> {
    val ten = number / 10 % 10
    val unit = number % 10
    return buildList {
        if (number >= 100) add(hundreds[number / 100])
        if (ten == 1) {
            add(teens[unit])
        } else {
            if (ten > 0) add(tens[ten])
            if (unit > 0) add(digitName(unit, gender))
        }
    }
}

internal fun withAnd(words: List<String>): String =
    if (words.size < 2) words.joinToString("") else "${words.dropLast(1).joinToString(" ")} и ${words.last()}"
