package io.github.dizag.trackpad.ui

/** A language the application is written in; [tag] names it to Android. */
enum class AppLanguage(val tag: String) {
    ENGLISH("en"),
    BULGARIAN("bg"),
    FRENCH("fr"),
}

/** The language the user chose; English until then. */
interface LanguageStore {
    var current: AppLanguage
}

/** What the screen where the language is chosen needs from the application. */
interface LanguageHost {
    val languageStore: LanguageStore
}
