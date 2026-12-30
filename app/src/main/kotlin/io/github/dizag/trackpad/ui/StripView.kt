package io.github.dizag.trackpad.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.panel.PanelId
import io.github.dizag.trackpad.core.typing.SpokenLanguage

/** What holding a talk button says. */
interface TalkActions {
    fun talkDown(spoken: SpokenLanguage)

    fun talkUp(spoken: SpokenLanguage)

    /** The hold was interrupted, not ended by the finger or a turn of the screen. */
    fun talkCancelled(spoken: SpokenLanguage)
}

/** Everything the strip reports. */
interface StripListener : TalkActions, FieldActions

/**
 * The strip: a talk button for each spoken language, the field, the buttons of the panels and the
 * button of the settings. How they are arranged is up to the layout. It gives events and shows a
 * text and which panel button is lit.
 */
class StripView(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    /** [beingReplaced] is for the talk buttons, see [TalkButton.connect]. */
    fun connect(listener: StripListener, beingReplaced: () -> Boolean) {
        TALK_BUTTONS.forEach { (id, spoken) ->
            findViewById<TalkButton>(id).connect(
                onDown = { listener.talkDown(spoken) },
                onUp = { listener.talkUp(spoken) },
                onCancel = { listener.talkCancelled(spoken) },
                beingReplaced = beingReplaced,
            )
        }
        findViewById<FieldView>(R.id.field).connect(listener)
    }

    fun connectSettings(onSettings: () -> Unit) =
        findViewById<View>(R.id.settings_button).setOnClickListener { onSettings() }

    fun connectPanels(onPanel: (PanelId) -> Unit) = PANEL_BUTTONS.forEach { (id, panel) ->
        findViewById<View>(id).setOnClickListener { onPanel(panel) }
    }

    /** Lights the button of [shown]; the trackpad has none. */
    fun lightPanel(shown: PanelId) = PANEL_BUTTONS.forEach { (id, panel) ->
        findViewById<View>(id).isActivated = panel == shown
    }

    fun show(text: String) {
        findViewById<FieldView>(R.id.field).text = text
    }

    /** A swipe along the field that starts at the edge must not go back. */
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        keepSideSwipes()
    }

    private companion object {
        val TALK_BUTTONS = listOf(
            R.id.talk_bulgarian to SpokenLanguage.BULGARIAN,
            R.id.talk_english to SpokenLanguage.ENGLISH,
            R.id.talk_french to SpokenLanguage.FRENCH,
        )

        val PANEL_BUTTONS = listOf(
            R.id.arrows_button to PanelId.ARROWS,
            R.id.numbers_button to PanelId.NUMBERS,
            R.id.letters_button to PanelId.LETTERS,
        )
    }
}
