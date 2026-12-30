package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.dictation.SAMPLE_RATE

/** Every number of the skin, so that its look is tuned in one place. Lengths are in dp, rates per second. */
data class SkinConfig(
    val strength: Float = 0.35f,
    /** Distance from the finger to the ring that the wave lights up. */
    val radius: Float = 80f,
    /** Side of a hexagon. */
    val cell: Float = 14f,
    /** Side of a triangle, in sides of a hexagon. */
    val triangleScale: Float = 1.9f,
    /** Width of the wave, in radii. */
    val waveWidth: Float = 0.36f,
    /** How far a corner is pushed, in wave widths at full strength. */
    val push: Float = 1.1f,
    /** How fast the wave rises under a new finger and fades after it. */
    val pressRate: Float = 9f,
    /** How fast a corner and its glow follow the wave. */
    val followRate: Float = 18f,
    val glowGain: Float = 1.3f,
    /** How narrow the lit ring is. */
    val glowFocus: Float = 1.5f,
    /** How far inside the pushed ring the light is, in wave widths. */
    val glowInset: Float = 0.7f,
    /** A corner this close to its target no longer moves. */
    val restDistance: Float = 0.05f,
    /** A press this close to full or to none no longer changes. A faded one then leaves no corner 0.1 away. */
    val restPress: Float = 0.004f,
    /** Samples of the sound in a second. */
    val soundRate: Int = SAMPLE_RATE,
    /** Bands of the sound; each is shown by two bars, one on each side. */
    val bands: Int = 36,
    /** Frequencies of the first and the last band, in Hz. */
    val lowestFrequency: Float = 100f,
    val highestFrequency: Float = 6000f,
    /** A band listens for tones at most this far apart, in Hz. A tone half this far from a probed one is still heard nearly in full: about 1.4 dB less. */
    val toneSpacing: Float = 50f,
    /** Loudness that gives no height and full height, in dB of full scale. To be set on the phone. */
    val floorDb: Float = -65f,
    val ceilingDb: Float = -20f,
    /** Above 1, so that quiet speech stays low and loud speech stands out. */
    val loudnessPower: Float = 1.5f,
    /** How fast a bar grows and how fast it shrinks. */
    val riseRate: Float = 30f,
    val fallRate: Float = 11f,
    /** A height this close to its target no longer moves. */
    val restHeight: Float = 0.001f,
    /** Radius of the circle the bars start from, and how much the loudness of all sound adds to it. */
    val ringRadius: Float = 70f,
    val ringSwell: Float = 5f,
    val barShortest: Float = 2f,
    val barLongest: Float = 80f,
    val barThinnest: Float = 1.3f,
    val barThickest: Float = 2.8f,
    /** Room for the glow beyond the longest bar. */
    val glowRoom: Float = 5f,
    /** Kept free between the equaliser and the edge of the pad. */
    val padInset: Float = 6f,
    /** Colours, as opaque ARGB. */
    val quietColor: Int = 0xFF1E4260.toInt(),
    val middleColor: Int = 0xFF7DD3FC.toInt(),
    val loudColor: Int = 0xFFF0FAFF.toInt(),
    val gridColor: Int = 0xFF243648.toInt(),
)
