package io.github.dizag.trackpad.core.text

import kotlin.test.Test
import kotlin.test.assertEquals

class EnglishNumbersTest {
    private fun check(vararg expected: Pair<String, String>) =
        expected.forEach { (spoken, written) -> assertEquals(written, EnglishNumbers.inDigits(spoken)) }

    @Test
    fun `numbers from ten up become digits`() = check(
        "I need ten eggs." to "I need 10 eggs.",
        "Twenty-five people came." to "25 people came.",
        "twenty five and thirty" to "25 and 30",
        "one hundred and five steps" to "105 steps",
        "one hundred twenty three" to "123",
        "two thousand twenty six" to "2026",
        "twelve hundred" to "1200",
        "five hundred and twenty thousand" to "520000",
        "one thousand two hundred and thirty four" to "1234",
    )

    @Test
    fun `a round number of millions keeps its word`() = check(
        "about five million people" to "about 5 million people",
        "three point five million" to "3.5 million",
        "two million three hundred thousand" to "2300000",
    )

    @Test
    fun `a year said in two halves is one number`() = check(
        "in nineteen eighty-four" to "in 1984",
        "since twenty twenty six" to "since 2026",
        "fifty sixty people" to "50 60 people",
    )

    @Test
    fun `digits said one by one are one number`() = check(
        "Call zero eight eight seven, please." to "Call 0887, please.",
    )

    @Test
    fun `a decimal point is written`() = check(
        "It is three point one four." to "It is 3.14.",
        "zero point five" to "0.5",
        "at this point ten left" to "at this point 10 left",
        "one point for you" to "one point for you",
    )

    @Test
    fun `a small number in a sentence stays a word`() = check(
        "No one knows, one of them is here." to "No one knows, one of them is here.",
        "one or two days" to "one or two days",
        "this one two days ago" to "this one two days ago",
    )

    @Test
    fun `a small number said alone becomes a digit`() = check("Five." to "5.", "seven" to "7", "One, two." to "1, 2.")

    @Test
    fun `two numbers joined by and stay two`() = check(
        "between one hundred and two hundred" to "between 100 and 200",
        "between one thousand and two thousand" to "between 1000 and 2000",
    )

    @Test
    fun `a hundred is a number only with more after it`() = check(
        "a hundred times" to "a hundred times",
        "a hundred and fifty grams" to "150 grams",
    )

    @Test
    fun `parts of other words and ordinals are left alone`() = check(
        "the twenty-first of May" to "the twenty-first of May",
        "the twenty first day" to "the twenty first day",
        "a ten-year plan, often" to "a ten-year plan, often",
        "a hundred and tenth" to "a hundred and tenth",
        "ten's place" to "ten's place",
    )

    @Test
    fun `text without numbers and digits already written stay`() = check(
        "" to "",
        "Hello there." to "Hello there.",
        "It costs 25 euros." to "It costs 25 euros.",
    )
}
