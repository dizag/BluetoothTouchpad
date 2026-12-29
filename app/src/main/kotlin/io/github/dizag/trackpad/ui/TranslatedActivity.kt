package io.github.dizag.trackpad.ui

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** A screen in the language chosen in the application, whatever the language of the phone is. */
abstract class TranslatedActivity : Activity() {
    private lateinit var shownIn: AppLanguage

    // The application is not attached to the screen yet, so it is reached through the context.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(newBase)
        shownIn = chosenLanguage(newBase)
        applyOverrideConfiguration(Configuration().apply { setLocale(Locale.forLanguageTag(shownIn.tag)) })
    }

    /** Another screen may have changed the language in the meantime. */
    override fun onStart() {
        super.onStart()
        if (chosenLanguage(this) != shownIn) recreate()
    }

    private fun chosenLanguage(context: Context) =
        (context.applicationContext as LanguageHost).languageStore.current
}
