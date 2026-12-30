package io.github.dizag.magnifier.voice

import io.github.dizag.magnifier.core.voice.KitchenAmounts
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Runs both on the computer and on a phone, for Android has regular expressions of its own: the words must be the same.
 * The rules themselves are tested in the core.
 */
class KitchenAmountsEverywhereTest {
    @Test
    fun unitsAndFractions() = assertInWords(
        "Продукти: 500 г. брашно, 1½ ч.ч. мляко, 2 бр. яйца, 1/2 ч.л. сол",
        "Продукти: пет стотин грама брашно, една и половина чаени чаши мляко, два броя яйца, половин чаена лъжица сол",
    )

    @Test
    fun rangesAndBrackets() = assertInWords(
        "3-4 с.л. олио, 1-1,5 кг месо, 1 пак. мая (7 г)",
        "три-четири супени лъжици олио, един до едно цяло и пет килограма месо, един пакет мая (седем грама)",
    )

    @Test
    fun degreesTimeAndLatinUnits() = assertInWords(
        "Печете на 180°С за 1 ч. и 15 мин. Поднесете с 200 ml айрян.",
        "Печете на сто и осемдесет градуса за един час и петнайсет минути. Поднесете с двеста милилитра айрян.",
    )

    @Test
    fun peopleAndTheNextLine() = assertInWords(
        "За 4 човека\n80 г. масло, 1.500 л вода и няколко ск. чесън",
        "За четирима човека\nосемдесет грама масло, 1,500 л вода и няколко скилидки чесън",
    )

    @Test
    fun yearsAgesAndTelephonesStay() = "Рецепта от 1985 г. за дете на 4 г., тел. 0888 123 456, стр. 1/2".let {
        assertInWords(it, it)
    }

    private fun assertInWords(written: String, said: String) = assertEquals(said, KitchenAmounts.inWords(written))
}
