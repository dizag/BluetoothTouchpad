package io.github.dizag.trackpad.ui.settings

import android.view.ViewGroup
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.hid.HostId

/** One screen of the settings: it puts its rows into the place given to it. */
interface SettingsScreen {
    fun show(rows: ViewGroup)
}

/** Where a screen can take the user. */
interface SettingsNavigation {
    /** The screen of one computer. */
    fun openComputer(id: HostId)

    /** Shows this phone to a new computer. */
    fun pair()

    fun rename(title: CharSequence)

    /** Everything seen is to be written again in the language just chosen. */
    fun languageChanged()

    fun close()
}

/** What a screen was opened with; [computer] is for the screen of one computer. */
class SettingsRequest(val computer: HostId?, val navigation: SettingsNavigation)

/**
 * A screen as the settings know it; [key] names it in the intent that opens it. One that is not
 * [listed] is reached from another screen.
 */
class SettingsEntry(
    val key: String,
    val title: Int,
    val listed: Boolean = true,
    val create: (SettingsHost, SettingsRequest) -> SettingsScreen,
)

/** The key of the screen of one computer. */
const val COMPUTER_SCREEN = "computer"

/** The screens in the order of the list. */
val settingsEntries = listOf(
    SettingsEntry("touch", R.string.settings_touch) { host, _ -> TouchScreen(host.settingsStore) },
    SettingsEntry("scroll", R.string.settings_scroll) { host, _ ->
        ScrollScreen(host.settingsStore, host.status, host.computers, host.profileEditor)
    },
    SettingsEntry("dictation", R.string.settings_dictation) { host, _ -> DictationScreen(host.settingsStore) },
    SettingsEntry("look", R.string.settings_look) { host, _ -> LookScreen(host.skinSettingsStore) },
    SettingsEntry("computers", R.string.settings_computers) { host, request ->
        ComputersScreen(
            host.computers,
            host.pairedComputers,
            host.status,
            host.linkControl,
            host.newComputerAnswers,
            request.navigation,
        )
    },
    SettingsEntry("probe", R.string.settings_probe) { host, _ ->
        LayoutProbeScreen(
            host.status,
            host.layoutProbe,
            host.profileEditor,
            host.computers,
            host.newComputerAnswers,
        )
    },
    SettingsEntry("language", R.string.settings_language) { host, request ->
        LanguageScreen(host.languageStore, request.navigation)
    },
    SettingsEntry(COMPUTER_SCREEN, R.string.settings_computer, listed = false) { host, request ->
        ComputerScreen(
            request.computer,
            host.computers,
            host.profileEditor,
            host.status,
            host.linkControl,
            host.newComputerAnswers,
            request.navigation,
        )
    },
)
