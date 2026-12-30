package io.github.dizag.trackpad.ui

import android.app.Activity
import io.github.dizag.trackpad.ScreenCallbacks

/**
 * Makes a screen again when another one changed the language in the meantime. Screens that
 * do not stand on a [TranslatedContext] are left alone.
 */
class LanguageWatch(private val chosen: () -> AppLanguage) : ScreenCallbacks {
    override fun onActivityStarted(activity: Activity) {
        val shown = activity.baseContext as? TranslatedContext ?: return
        started(shown.language, activity::recreate)
    }

    fun started(shownIn: AppLanguage, recreate: () -> Unit) {
        if (shownIn != chosen()) recreate()
    }
}
