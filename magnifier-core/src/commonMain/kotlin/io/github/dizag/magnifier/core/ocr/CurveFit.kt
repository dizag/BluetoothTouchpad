package io.github.dizag.magnifier.core.ocr

/** Lays a polynomial through scattered points so that the sum of the squared distances is the least. */
internal class CurveFit(degree: Int) {
    private val size = degree + 1

    /** Sums of the powers of the part, and of the offset times those powers. */
    private val powers = DoubleArray(2 * degree + 1)
    private val offsets = DoubleArray(size)

    fun add(part: Float, offset: Float) {
        var power = 1.0
        for (index in powers.indices) {
            powers[index] += power
            if (index < size) offsets[index] += power * offset
            power *= part
        }
    }

    /** Needs points at more different parts than the degree. */
    fun curve(): LineCurve {
        val rows = Array(size) { row -> DoubleArray(size + 1) { if (it < size) powers[row + it] else offsets[row] } }
        for (pivot in 0 until size) {
            for (row in 0 until size) {
                if (row == pivot) continue
                val share = rows[row][pivot] / rows[pivot][pivot]
                for (column in pivot..size) rows[row][column] -= share * rows[pivot][column]
            }
        }
        return LineCurve(FloatArray(size) { (rows[it][size] / rows[it][it]).toFloat() })
    }
}
