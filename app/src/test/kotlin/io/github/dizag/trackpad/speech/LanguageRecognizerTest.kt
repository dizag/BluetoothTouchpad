package io.github.dizag.trackpad.speech

import io.github.dizag.trackpad.core.dictation.Recognition
import io.github.dizag.trackpad.core.typing.SpokenLanguage
import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageRecognizerTest {
    @Test
    fun aRecordingGoesToTheModelOfItsLanguage() {
        val heard = mutableListOf<Recognition>()
        val recognizer = LanguageRecognizer { spoken ->
            ModelRecognizer { samples, onResult -> onResult(Recognition.Text("$spoken ${samples.size}")) }
        }

        SpokenLanguage.entries.forEach { spoken ->
            recognizer.recognize(FloatArray(3), spoken) { heard.add(it) }
        }

        assertEquals<List<Recognition>>(SpokenLanguage.entries.map { Recognition.Text("$it 3") }, heard)
    }
}
