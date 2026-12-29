package io.github.dizag.trackpad.ui.settings

import io.github.dizag.trackpad.bluetooth.Pairing
import io.github.dizag.trackpad.core.hid.LinkControl
import io.github.dizag.trackpad.core.profile.ProfileEditor
import io.github.dizag.trackpad.core.settings.SettingsStore
import io.github.dizag.trackpad.ui.ComputerList
import io.github.dizag.trackpad.ui.LinkStatus

/** What the settings screens need from the application; each screen gets only its part. */
interface SettingsHost {
    val settingsStore: SettingsStore
    val computers: ComputerList
    val profileEditor: ProfileEditor
    val status: LinkStatus
    val linkControl: LinkControl
    val layoutProbe: ProbeControl
    val pairing: Pairing

    fun retryLink()
}
