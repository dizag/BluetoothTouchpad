package io.github.dizag.trackpad.ui.panel

/** Where a key is. */
data class KeyRect(val id: Int, val left: Float, val top: Float, val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float) = x >= left && x < right && y >= top && y < bottom
}

/** The keys of [rows] filling [width] by [height], with [gap] between neighbours. */
fun keyRects(rows: List<KeyRow>, width: Float, height: Float, gap: Float): List<KeyRect> {
    val heights = rows.sumOf { it.height.toDouble() }.toFloat()
    val half = gap / 2
    var top = 0f
    return rows.flatMap { row ->
        val bottom = top + height * row.height / heights
        val widths = row.keys.sumOf { it.weight.toDouble() }.toFloat()
        var left = 0f
        val rects = row.keys.map { key ->
            val right = left + width * key.weight / widths
            KeyRect(key.id, left + half, top + half, right - half, bottom - half).also { left = right }
        }
        top = bottom
        rects
    }
}

/** The key under a point; null where there is none. */
fun List<KeyRect>.keyAt(x: Float, y: Float): Int? = firstOrNull { it.contains(x, y) }?.id
