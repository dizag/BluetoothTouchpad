package io.github.dizag.trackpad.skin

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
)
