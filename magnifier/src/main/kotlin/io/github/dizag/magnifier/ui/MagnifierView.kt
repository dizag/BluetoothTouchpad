package io.github.dizag.magnifier.ui

import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.widget.Button
import io.github.dizag.magnifier.R
import io.github.dizag.magnifier.core.text.ReadingLanguage

/** What the person asks for with the buttons. */
interface ScreenWishes {
    fun torch(on: Boolean)
    fun capture()
    fun readAgain()
    fun stop()
    fun newPhoto()

    /** Null is the language that the page is found to be in. */
    fun choose(language: ReadingLanguage?)
    fun accept(offer: Offer)
    fun send(text: String)
    fun stopSending()
}

/** Draws a [ScreenContent] on the layout in [root]. What to show is decided there, not here. */
class MagnifierView(private val root: View, private val wishes: ScreenWishes) {
    private val camera: View = root.findViewById(R.id.camera)
    private val cameraNotice: NoticeView = root.findViewById(R.id.camera_notice)
    private val page: View = root.findViewById(R.id.page)
    private val pageNotice: NoticeView = root.findViewById(R.id.page_notice)
    private val photo: PhotoView = root.findViewById(R.id.photo)
    private val torch: Button = root.findViewById(R.id.torch)
    private val capture: Button = root.findViewById(R.id.capture)
    private val newPhoto: Button = root.findViewById(R.id.new_photo)
    private val read: Button = root.findViewById(R.id.read)
    private val send: Button = root.findViewById(R.id.send)
    private val sendPress = OnePress(SystemClock::uptimeMillis)
    private val languages = LanguageRow(root, wishes::choose)

    val reading = ReadingPane(root.findViewById(R.id.reading), root.findViewById(R.id.page_text))

    init {
        torch.setOnClickListener { wishes.torch(!torch.isSelected) }
        capture.setOnClickListener { wishes.capture() }
        newPhoto.setOnClickListener { wishes.newPhoto() }
    }

    fun show(content: ScreenContent, picture: Bitmap?) {
        root.keepScreenOn = content.staysAwake
        showPlaces(content.showsPage)
        photo.show(picture)
        reading.show(content.text)
        cameraNotice.show(content.notice.takeUnless { content.showsPage }, wishes::accept)
        pageNotice.show(content.notice.takeIf { content.showsPage }, wishes::accept)
        languages.show(content.chosen)
        torch.show(content.torch)
        capture.show(content.capture)
        newPhoto.show(content.newPhoto)
        read.show(content.read)
        showReading(content.readStops)
        showSending(content.send, content.text)
    }

    /** The camera lies under the page and must not be found there by a finger or a screen reader. */
    private fun showPlaces(showsPage: Boolean) {
        page.visibility = if (showsPage) View.VISIBLE else View.INVISIBLE
        camera.isEnabled = !showsPage
        camera.importantForAccessibility =
            if (showsPage) View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS else View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    private fun showReading(stops: Boolean) {
        read.setText(if (stops) R.string.stop else R.string.read_again)
        read.contentDescription = if (stops) root.context.getString(R.string.stop_description) else null
        read.setCompoundDrawablesRelativeWithIntrinsicBounds(0, if (stops) R.drawable.ic_stop else R.drawable.ic_read, 0, 0)
        read.setOnClickListener { if (stops) wishes.stop() else wishes.readAgain() }
    }

    private fun showSending(key: SendKey, text: String) {
        sendPress.shows(key)
        send.show(key.key)
        send.setText(key.label)
        send.contentDescription = key.description?.let(root.context::getString)
        send.setOnClickListener {
            sendPress.press { if (key == SendKey.STOP) wishes.stopSending() else wishes.send(text) }
        }
    }

    private fun Button.show(key: Key) {
        visibility = when (key) {
            Key.HIDDEN -> View.GONE
            Key.EMPTY -> View.INVISIBLE
            Key.DISABLED, Key.ENABLED, Key.LIT -> View.VISIBLE
        }
        isEnabled = key == Key.ENABLED || key == Key.LIT
        isSelected = key == Key.LIT
    }
}
