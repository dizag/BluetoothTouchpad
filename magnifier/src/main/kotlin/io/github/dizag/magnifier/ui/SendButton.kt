package io.github.dizag.magnifier.ui

import android.os.SystemClock
import android.widget.Button

/** A [button] that sends the text and stops the sending. There is one under the page and one over the camera. */
internal class SendButton(private val button: Button, private val wishes: ScreenWishes) {
    private val onePress = OnePress(SystemClock::uptimeMillis)

    fun show(key: SendKey, text: String) {
        onePress.shows(key)
        button.show(key.key)
        button.setText(key.label)
        button.contentDescription = key.description?.let(button.context::getString)
        button.setOnClickListener {
            onePress.press { if (key == SendKey.STOP) wishes.stopSending() else wishes.send(text) }
        }
    }
}
