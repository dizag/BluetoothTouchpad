package io.github.dizag.trackpad.ui

import io.github.dizag.trackpad.core.hid.HostId
import io.github.dizag.trackpad.core.profile.ComputerProfile
import io.github.dizag.trackpad.core.profile.FirstConnectAnswers

/**
 * The first-connect answers as the settings give them: [refresh] makes the screens see the new
 * profile, which nothing else tells them of when it equals the assumed one.
 */
class AnswersFromSettings(
    private val answers: FirstConnectAnswers,
    private val refresh: () -> Unit,
) : FirstConnectAnswers {
    override fun save(profile: ComputerProfile) {
        answers.save(profile)
        refresh()
    }

    override fun dismiss(host: HostId) = answers.dismiss(host)
}
