package io.github.dizag.trackpad.core.typing

import kotlin.test.Test
import kotlin.test.assertEquals

class PlainTextTest {
    private fun assertPlain(expected: String, text: String) =
        assertEquals(expected, text.withPlainMarks())

    @Test
    fun aFractionIsWrittenWithDigits() {
        assertPlain("1/2 ч.л.", "½ ч.л.")
        assertPlain("1/4 1/2 3/4 1/3 2/3 1/8 3/8 5/8 7/8", "¼ ½ ¾ ⅓ ⅔ ⅛ ⅜ ⅝ ⅞")
    }

    @Test
    fun theFifthsAndSixthsAreWrittenWithDigits() {
        assertPlain("1/5 2/5 3/5 4/5 1/6 5/6", "⅕ ⅖ ⅗ ⅘ ⅙ ⅚")
        assertPlain("1 1/5 кг", "1⅕ кг")
    }

    @Test
    fun theFractionSlashIsASlash() = assertPlain("1/2 ч.л.", "1\u20442 ч.л.")

    @Test
    fun aFractionStandsApartFromTheNumberBeforeIt() {
        assertPlain("1 1/2 кг", "1½ кг")
        assertPlain("1 1/2 кг", "1 ½ кг")
    }

    @Test
    fun dashesBecomeHyphens() {
        assertPlain("10-12", "10–12")
        assertPlain("- - - - - -", "\u2010 \u2011 \u2012 \u2013 \u2014 \u2212")
    }

    @Test
    fun quotesBecomeStraight() {
        assertPlain("\"Да\" \"oui\"", "„Да“ «oui»")
        assertPlain("\"yes\"", "“yes”")
    }

    @Test
    fun theEllipsisAndTheTimesSignAreSpelledOut() {
        assertPlain("и...", "и…")
        assertPlain("2x3", "2×3")
    }

    @Test
    fun noBreakAndThinSpacesAreSpaces() = assertPlain("5 g de sel", "5\u00A0g\u2009de\u202Fsel")

    @Test
    fun tabsAndSpacesOfOtherWidthsAreSpaces() {
        for (space in listOf('\t') + ('\u2000'..'\u200A')) assertPlain("2 3", "2${space}3")
    }

    @Test
    fun aBulletAtALineStartIsAHyphen() {
        assertPlain("- сол\n- захар\n  - мед", "• сол\n• захар\n  • мед")
        assertPlain(" - сол", "\u00A0• сол")
    }

    @Test
    fun aBulletInsideALineStays() = assertPlain("сол • захар", "сол • захар")

    /** The apostrophes are the Latin layout's to write. */
    @Test
    fun whatNeedsNoPlainingStays() = assertPlain("l’œuf,\n2 (ou 3)", "l’œuf,\n2 (ou 3)")
}
