package io.github.dizag.magnifier.voice

import ai.onnxruntime.OrtSession
import io.github.dizag.magnifier.core.voice.BulgarianSentences
import io.github.dizag.magnifier.core.voice.SentenceVoice
import io.github.dizag.magnifier.core.voice.VoiceData

/**
 * The Bulgarian voice bgmtts2 with its three networks.
 *
 * @param rewrite what the text becomes before anything else is done with it
 */
class VoiceModel(
    stress: OrtSession,
    text: OrtSession,
    decoder: OrtSession,
    data: VoiceData,
    rewrite: (String) -> String = { it },
) : SentenceVoice by BulgarianSentences(OnnxStress(stress), OnnxSound(text, decoder), data, rewrite)
