package io.github.dizag.trackpad.ui

import android.content.Context
import io.github.dizag.trackpad.R
import io.github.dizag.trackpad.core.dictation.DictationNote

/** What the field says about [note]; nothing before the first one. */
fun Context.describe(note: DictationNote?): String = when (note) {
    null -> ""
    is DictationNote.Text -> note.text
    is DictationNote.Skipped -> getString(R.string.note_skipped, note.characters)
    DictationNote.Listening -> getString(R.string.note_listening)
    DictationNote.NothingHeard -> getString(R.string.note_nothing_heard)
    DictationNote.Interrupted -> getString(R.string.note_interrupted)
    DictationNote.NoModel -> getString(R.string.note_no_model)
    DictationNote.MicUnavailable -> getString(R.string.note_mic_unavailable)
    DictationNote.MicRefused -> getString(R.string.note_mic_refused)
    DictationNote.NoLink -> getString(R.string.note_no_link)
    DictationNote.Deleted -> getString(R.string.note_deleted)
    DictationNote.StillTyping -> getString(R.string.note_still_typing)
    DictationNote.CaretElsewhere -> getString(R.string.note_caret_elsewhere)
    DictationNote.Entered -> getString(R.string.note_entered)
}
