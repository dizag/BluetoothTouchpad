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

/** What a translated screen needs from the application. */
interface LanguageHost {
    val languageStore: LanguageStore
}
