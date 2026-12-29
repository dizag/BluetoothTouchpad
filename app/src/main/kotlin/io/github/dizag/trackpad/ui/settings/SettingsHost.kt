package io.github.dizag.trackpad.ui.settings

import io.github.dizag.trackpad.bluetooth.Pairing
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.core.settings.SettingsStore
import io.github.dizag.trackpad.ui.ComputerList
import io.github.dizag.trackpad.ui.LanguageHost
import io.github.dizag.trackpad.ui.LinkStatus
import io.github.dizag.trackpad.ui.PairedList

/** What the settings screens need from the application; each screen gets only its part. */
interface SettingsHost : LanguageHost {
    val settingsStore: SettingsStore
    val computers: ComputerList
    val pairedComputers: PairedList
    val profileEditor: ProfileEditor
    val newComputerAnswers: FirstConnectAnswers
    val status: LinkStatus
    val linkControl: LinkControl
    val layoutProbe: ProbeControl
    val pairing: Pairing

    fun retryLink()
}
