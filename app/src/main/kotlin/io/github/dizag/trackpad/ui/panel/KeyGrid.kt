package io.github.dizag.trackpad.ui.panel

/** One key: an [id] that means something only to its panel, and how it looks. */
data class KeySpec(
    val id: Int,
    val label: String,
    /** The width, against the others of its row. */
    val weight: Float = 1f,
    /** For a label that is a symbol. */
    val description: String? = null,
    val textSp: Float = 24f,
    /** Whether being lit means that it is on, and a press turns it on or off. */
    val toggle: Boolean = false,
    /** How many rows it takes, from its own down. The rows below leave the place free. */
    val rows: Int = 1,
)

/** Keys side by side; [height] is against the other rows. */
data class KeyRow(
    val keys: List<KeySpec>,
    val height: Float = 1f,
    /** What the weights are against: more than their sum leaves the end of the row free. */
    val width: Float = keys.sumOf { it.weight.toDouble() }.toFloat(),
)

/** Fingers going down on keys and off them. */
interface KeyListener {
    fun keyDown(id: Int)

    fun keyUp(id: Int)

    /** The touch was taken away, not lifted. */
    fun keyCancelled(id: Int) = keyUp(id)
}

/** A surface of keys. */
interface KeyGrid {
    fun show(rows: List<KeyRow>, listener: KeyListener)

    fun setLit(id: Int, lit: Boolean)

    /** [description] is for a label that is a symbol. */
    fun setLabel(id: Int, label: String, description: String?)
}
