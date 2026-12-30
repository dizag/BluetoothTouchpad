package io.github.dizag.trackpad.ui.settings

import io.github.dizag.trackpad.bluetooth.PairedComputer
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.hid.LinkState
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.core.settings.SettingsStore
import io.github.dizag.trackpad.ports.Observed
import io.github.dizag.trackpad.ports.Refreshed
import io.github.dizag.trackpad.skin.SkinSettingsHost
import io.github.dizag.trackpad.ui.LanguageHost
import io.github.dizag.trackpad.ui.PairingHost

/** What the settings screens need from the application; each screen gets only its part. */
interface SettingsHost : LanguageHost, PairingHost, SkinSettingsHost {
    val settingsStore: SettingsStore
    val computers: Observed<List<ComputerProfile>?>
    val pairedComputers: Refreshed<List<PairedComputer>>
    val profileEditor: ProfileEditor
    val newComputerAnswers: FirstConnectAnswers
    val status: Observed<LinkState?>
    val linkControl: LinkControl
    val layoutProbe: ProbeControl
}
