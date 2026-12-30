package io.github.dizag.trackpad

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.dizag.trackpad.ui.AppLanguage
import io.github.dizag.trackpad.ui.TranslatedContext
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import io.github.dizag.magnifier.R as MagnifierR

@RunWith(AndroidJUnit4::class)
class TranslatedContextTest {
    private val app = ApplicationProvider.getApplicationContext<App>()

    @Test
    fun theTextsOfBothPartsAreInTheLanguage() {
        val texts = AppLanguage.entries.associateWith { language ->
            val screen = TranslatedContext(app, language)
            screen.getString(R.string.settings) to screen.getString(MagnifierR.string.magnifier_app_name)
        }

        val expected = mapOf(
            AppLanguage.ENGLISH to ("Settings" to "Magnifier"),
            AppLanguage.BULGARIAN to ("Настройки" to "Лупа"),
            AppLanguage.FRENCH to ("Réglages" to "Loupe"),
        )
        assertEquals(expected, texts)
    }
}
