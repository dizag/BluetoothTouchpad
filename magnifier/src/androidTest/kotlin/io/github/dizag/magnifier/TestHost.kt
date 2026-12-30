package io.github.dizag.magnifier

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.view.ContextThemeWrapper
import java.util.Locale

/** The least application that the magnifier can be in. */
class TestHost : Application(), MagnifierHost {
    /** A test chooses it; the language of the phone until then. */
    @Volatile
    var chosen: Locale? = null

    override val magnifierParts by lazy { MagnifierParts(this) }

    override val outlet = TestOutlet()

    override fun inChosenLanguage(base: Context): Context = chosen?.let { locale ->
        ContextThemeWrapper(base, 0).apply {
            applyOverrideConfiguration(Configuration().apply { setLocale(locale) })
        }
    } ?: base
}
