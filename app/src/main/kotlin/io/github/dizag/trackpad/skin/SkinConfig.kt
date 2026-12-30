package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.dictation.SAMPLE_RATE

/** A thin circle inside the bars, broken into [arcs] of which [share] is drawn. */
data class Ring(
    /** Radius in silence, and how much the loudness of all sound adds to it. */
    val radius: Float,
    val swell: Float,
    val arcs: Int,
    val share: Float,
    /** How fast it turns, in radians. */
    val turn: Float,
    val opacity: Float,
    val thickness: Float,
)

/** How fast frames follow each other. */
data class Pace(
    /** At most this many. */
    val framesPerSecond: Int = 60,
    /** The longest time a frame moves things by, in seconds, however late it is. */
    val longestStep: Float = 0.05f,
)

/** Every number of the skin, so that its look is tuned in one place. Lengths are in dp, rates per second. */
data class SkinConfig(
    val pace: Pace = Pace(),
    /**
     * Of the skin's thread: a little below the threads of the screen and of the touches. On the
     * scale of [android.os.Process], where a higher number gives way: 0 is ordinary, 10 background.
     */
    val threadPriority: Int = 5,
    /** The screen waits this long at most for the frame in progress when the surface goes. */
    val longestWaitMs: Long = 250,
    /** Before Android 13: how long after a change of battery saver the system animations are looked at again. */
    val askMotionAgainMs: Long = 1000,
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
    /** The lines are drawn in this many groups, each as lit as its lines are on average. */
    val glowGroups: Int = 8,
    /** A line of the grid at rest and fully lit. */
    val gridFaintest: Float = 0.75f,
    val gridClearest: Float = 1f,
    val gridThinnest: Float = 1f,
    val gridThickest: Float = 1.7f,
    /** The share of its opacity that the grid keeps while nothing touches it. */
    val gridAtRest: Float = 0.3f,
    /** How fast a touch brightens the grid, and how fast it fades after the last finger. */
    val litRate: Float = 6f,
    val quietRate: Float = 2.5f,
    /** A grid this close to quiet or to fully lit no longer changes. */
    val restLight: Float = 0.004f,
    /** How much of the grid's opacity the voice takes away. */
    val gridDimming: Float = 0.65f,
    /** How fast the voice appears and goes. */
    val voiceRate: Float = 9f,
    /** A voice this close to shown in full or to gone no longer changes: one hardly seen is gone. */
    val restVoice: Float = 0.01f,
    /** Samples of the sound in a second. */
    val soundRate: Int = SAMPLE_RATE,
    /** Bands of the sound; each is shown by two bars, one on each side. */
    val bands: Int = 36,
    /** Frequencies of the first and the last band, in Hz. */
    val lowestFrequency: Float = 100f,
    val highestFrequency: Float = 6000f,
    /**
     * A band listens for tones at most this far apart, in Hz. A tone half this far from a probed
     * one is still heard nearly in full: about 1.4 dB less.
     */
    val toneSpacing: Float = 50f,
    /**
     * Loudness that gives no height and full height, in dB of full scale. Both are estimates, not
     * measured on a phone.
     */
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
    val barFaintest: Float = 0.65f,
    val barClearest: Float = 1f,
    /** A bar higher than this glows: a wide line under it, as opaque as [barGlow] times the height above it. */
    val barGlowFrom: Float = 0.4f,
    val barGlow: Float = 0.4f,
    val barGlowThickness: Float = 6f,
    /** Room for the glow beyond the longest bar. */
    val glowRoom: Float = 5f,
    val rings: List<Ring> = listOf(
        Ring(radius = 62f, swell = 5f, arcs = 3, share = 0.74f, turn = 0.35f, opacity = 0.8f, thickness = 1.2f),
        Ring(radius = 53f, swell = 5f, arcs = 60, share = 0.35f, turn = -0.25f, opacity = 0.55f, thickness = 3f),
        Ring(radius = 43f, swell = 6f, arcs = 2, share = 0.62f, turn = -0.9f, opacity = 0.95f, thickness = 1.6f),
        Ring(radius = 32f, swell = 7f, arcs = 4, share = 0.55f, turn = 1.2f, opacity = 0.75f, thickness = 1.2f),
        Ring(radius = 20f, swell = 8f, arcs = 1, share = 1f, turn = 0f, opacity = 0.5f, thickness = 1f),
    ),
    /** Loudness whose colour the rings have in silence, and how much the loudness of all sound adds to it. */
    val ringShade: Float = 0.4f,
    val ringShadeSwell: Float = 0.35f,
    /** Colours, as opaque ARGB. */
    val quietColor: Int = 0xFF1E4260.toInt(),
    val middleColor: Int = 0xFF7DD3FC.toInt(),
    val loudColor: Int = 0xFFF0FAFF.toInt(),
    val gridColor: Int = 0xFF243648.toInt(),
)
