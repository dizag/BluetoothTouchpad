package io.github.dizag.trackpad.ui.panel

/** Where a key is. */
data class KeyRect(val id: Int, val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float) = x >= left && x < right && y >= top && y < bottom
}

/** The keys of [rows] filling [width] by [height], with [gap] between neighbours. */
fun keyRects(rows: List<KeyRow>, width: Float, height: Float, gap: Float): List<KeyRect> {
    val heights = rows.sumOf { it.height.toDouble() }.toFloat()
    // Where each row begins, and last where they all end.
    val edges = rows.runningFold(0f) { top, row -> top + height * row.height / heights }
    val half = gap / 2
    return rows.flatMapIndexed { index, row ->
        var left = 0f
        row.keys.map { key ->
            val right = left + width * key.weight / row.width
            val bottom = edges[index + key.rows]
            KeyRect(key.id, left + half, edges[index] + half, right - half, bottom - half).also { left = right }
        }
    }
}

/** The key under a point; null where there is none. */
fun List<KeyRect>.keyAt(x: Float, y: Float): Int? = firstOrNull { it.contains(x, y) }?.id
