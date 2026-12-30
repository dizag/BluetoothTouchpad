package io.github.dizag.trackpad.ui

import android.app.Activity
import android.content.Context

/** What a translated screen needs from the application. */
interface TranslationHost {
    /** What a screen stands on instead of [base], to be in the language chosen in the application. */
    fun inChosenLanguage(base: Context): Context
}

/** A screen in the language chosen in the application, whatever the language of the phone is. */
abstract class TranslatedActivity : Activity() {
    // The application is not attached to the screen yet, so it is reached through the context.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext((newBase.applicationContext as TranslationHost).inChosenLanguage(newBase))
    }
}
