package io.github.dizag.trackpad.skin

import io.github.dizag.trackpad.core.dictation.LONGEST_RECORDING_MS
import io.github.dizag.trackpad.core.dictation.SAMPLE_RATE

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
    /** Between two fingers, over about this distance, the push of one turns into that of the other. */
    val melt: Float = 24f,
    /** How far a corner is pushed, in wave widths at full strength. */
    val push: Float = 1.1f,
    /** How fast the wave rises under a new finger and fades after it. */
    val pressRate: Float = 9f,
    /** How fast a corner and its glow follow the wave. */
    val followRate: Float = 18f,
    /** How fast a corner goes back and the grid goes quiet once the wave has passed: the lower, the longer the trail of the finger. */
    val trailRate: Float = 1.2f,
    val glowGain: Float = 1.3f,
    /** How narrow the lit ring is. */
    val glowFocus: Float = 1.5f,
    /** How far inside the pushed ring the light is, in wave widths. */
    val glowInset: Float = 0.7f,
    /** A corner this close to its target no longer moves. */
    val restDistance: Float = 0.05f,
    /** A glow this close to its target no longer changes. */
    val restGlow: Float = 0.004f,
    /** A press this close to full or to none no longer changes. A faded one then leaves no corner 0.1 away. */
    val restPress: Float = 0.004f,
    /** The lines are drawn in groups: this many steps of their glow, and of how clearly they are seen. */
    val glowGroups: Int = 8,
    val sightGroups: Int = 16,
    /** A line of the grid without glow and with all of it. */
    val gridFaintest: Float = 0.75f,
    val gridClearest: Float = 1f,
    val gridThinnest: Float = 1f,
    val gridThickest: Float = 1.7f,
    /**
     * The grid is seen in full to the top of the wave; over the next [sightFade], about five hexagons,
     * it disappears. Together less than half of a phone's short side, so that its ends stay unseen.
     */
    val sightRadius: Float = 90f,
    val sightFade: Float = 120f,
    /** How fast a touch brightens the grid around it. */
    val litRate: Float = 12f,
    /** A corner this close to unseen or to fully lit no longer changes. */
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
    /** How fast a bar or a line of the trace grows, and how fast a bar shrinks. */
    val riseRate: Float = 30f,
    val fallRate: Float = 11f,
    /** The height of a bar or of a line of the trace this close to its target no longer moves. */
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
    /** The trace of the voice has a line for each second that a recording can have. */
    val traceSeconds: Int = (LONGEST_RECORDING_MS / 1000).toInt(),
    /** Radius of the circle its lines start from. */
    val traceRadius: Float = 24f,
    val traceShortest: Float = 1.5f,
    val traceLongest: Float = 30f,
    val traceThickness: Float = 1.4f,
    val traceOpacity: Float = 0.9f,
    /** Loudness whose colour a silent second has, and how much a loud one adds to it. */
    val traceShade: Float = 0.3f,
    val traceShadeSwell: Float = 0.6f,
    /** The arc that shows the parts of the second. */
    val secondRadius: Float = 63f,
    val secondThickness: Float = 2f,
    val secondOpacity: Float = 0.95f,
    /** How fast the ring of the second turns, in radians, and how fast it comes to that speed. */
    val turnSpeed: Float = 0.35f,
    val turnRate: Float = 5f,
    /** The turn of the trace, in turns of the other ring; below 0 it goes the other way. */
    val traceTurn: Float = -0.8f,
    /**
     * A new word is a loudness more than [wordJump] above the usual one, which follows the loudness by
     * [usualRate]. It changes the direction of the rings, at most once in [turnPause] seconds. The next
     * word counts only once the loudness has been no more than [wordJump] above the usual again, so one
     * steady rise is never two words, whatever these values are.
     */
    val usualRate: Float = 4f,
    val wordJump: Float = 0.2f,
    val turnPause: Float = 0.5f,
    /** What is not reached yet: the circle under the arc and the lines of the seconds to come. */
    val trackThickness: Float = 1f,
    val trackOpacity: Float = 0.6f,
    /** Colours, as opaque ARGB. */
    val quietColor: Int = 0xFF1E4260.toInt(),
    val middleColor: Int = 0xFF7DD3FC.toInt(),
    val loudColor: Int = 0xFFF0FAFF.toInt(),
    val gridColor: Int = 0xFF243648.toInt(),
)
