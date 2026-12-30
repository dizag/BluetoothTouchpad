package io.github.dizag.trackpad.ui.panel

import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.command.StrokeNames
import io.github.dizag.trackpad.core.hid.Keys
import io.github.dizag.trackpad.core.panel.LettersKey
import io.github.dizag.trackpad.core.panel.LettersLayout
import io.github.dizag.trackpad.core.profile.HostOs

/**
 * A keyboard with letters. The keys are places on it: which letter comes out is up to the language
 * of the computer.
 */
class LettersPanel(
    private val grid: KeyGrid,
    private val text: (Int) -> String,
    private val actions: LettersActions,
) : KeyListener {
    private val mods = LettersLayout.rows.flatten().filterIsInstance<LettersKey.Modifier>().map { it.mod }

    init {
        grid.show(LettersLayout.rows.map { row -> KeyRow(row.map(::spec)) }, this)
    }

    /** [lit] are the bits of the modifiers that are on. */
    fun showLit(lit: Int) = mods.forEach { grid.setLit(idOf(it), lit and it != 0) }

    /** Names the modifiers as they are written on the keyboards of [os]. */
    fun showOs(os: HostOs) = mods.forEach {
        val cap = StrokeNames.cap(it, os)
        grid.setLabel(idOf(it), cap.label, cap.spoken)
    }

    override fun keyDown(id: Int) = if (id < 0) actions.modDown(-id) else actions.keyDown(id)

    override fun keyUp(id: Int) = if (id < 0) actions.modUp(-id) else actions.keyUp(id)

    override fun keyCancelled(id: Int) = if (id < 0) actions.modCancelled(-id) else actions.keyUp(id)

    private fun spec(key: LettersKey): KeySpec = when (key) {
        is LettersKey.Plain -> plain(key)
        is LettersKey.Modifier -> modifier(key)
    }

    /** With no computer yet a Mac is assumed. */
    private fun modifier(key: LettersKey.Modifier): KeySpec {
        val cap = StrokeNames.cap(key.mod, HostOs.MAC)
        return KeySpec(idOf(key.mod), cap.label, key.width, cap.spoken, WORD_SP, toggle = true)
    }

    private fun plain(key: LettersKey.Plain): KeySpec {
        val label = LABELS[key.usage]?.let(text) ?: StrokeNames.key(key.usage)
        return KeySpec(
            key.usage,
            label,
            key.width,
            DESCRIPTIONS[key.usage]?.let(text),
            textSp = if (label.length == 1) SIGN_SP else WORD_SP,
        )
    }

    /** Apart from the usages, which are the ids of the other keys. */
    private fun idOf(mod: Int) = -mod

    private companion object {
        const val SIGN_SP = 22f

        /** A word has to fit in the width of one letter. */
        const val WORD_SP = 14f

        /** Shorter than the names of the keys. */
        val LABELS = mapOf(
            Keys.BACKSPACE to R.string.key_backspace,
            Keys.DELETE to R.string.key_delete,
        )

        val DESCRIPTIONS = mapOf(
            Keys.BACKSPACE to R.string.key_backspace_description,
            Keys.DELETE to R.string.key_delete_description,
            Keys.MINUS to R.string.key_minus_description,
            Keys.EQUAL to R.string.key_equal_description,
            Keys.LEFT_BRACKET to R.string.key_left_bracket_description,
            Keys.RIGHT_BRACKET to R.string.key_right_bracket_description,
            Keys.BACKSLASH to R.string.key_backslash_description,
            Keys.SEMICOLON to R.string.key_semicolon_description,
            Keys.APOSTROPHE to R.string.key_apostrophe_description,
            Keys.GRAVE to R.string.key_grave_description,
            Keys.COMMA to R.string.key_comma_description,
            Keys.PERIOD to R.string.key_point_description,
            Keys.SLASH to R.string.key_slash_description,
            Keys.UP_ARROW to R.string.key_up_description,
            Keys.DOWN_ARROW to R.string.key_down_description,
            Keys.LEFT_ARROW to R.string.key_left_description,
            Keys.RIGHT_ARROW to R.string.key_right_description,
        )
    }
}
