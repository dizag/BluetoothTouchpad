package io.github.dizag.trackpad.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageWatchTest {
    private var chosen = AppLanguage.ENGLISH
    private var made = 0
    private val watch = LanguageWatch { chosen }

    @Test
    fun aScreenInTheChosenLanguageIsLeftAlone() {
        watch.started(AppLanguage.ENGLISH) { made++ }
        assertEquals(0, made)
    }

    @Test
    fun aScreenIsMadeAgainWhenAnotherOneChangedTheLanguage() {
        chosen = AppLanguage.BULGARIAN
        watch.started(AppLanguage.ENGLISH) { made++ }
        assertEquals(1, made)

        watch.started(AppLanguage.BULGARIAN) { made++ }
        assertEquals(1, made)
    }
}
