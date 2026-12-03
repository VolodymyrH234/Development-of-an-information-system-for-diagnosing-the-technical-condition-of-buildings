package model

import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Незмінна матриця дійсних чисел розмірністю [rows] x [cols].
 */
data class DoubleMatrix(
    val rows: Int,
    val cols: Int,
    private val data: List<List<Double>>
) {
    init {
        require(rows >= 0 && cols >= 0) { "Розміри матриці не можуть бути від'ємними." }
        require(data.size == rows && data.all { it.size == cols }) {
            "Дані матриці не відповідають розмірності ${rows}x${cols}."
        }
    }

    operator fun get(row: Int, col: Int): Double = data[row][col]

    fun row(row: Int): List<Double> = data[row]

    fun column(col: Int): List<Double> = (0 until rows).map { r -> data[r][col] }

    fun withCellUpdated(row: Int, col: Int, value: Double): DoubleMatrix {
        val updated = data.mapIndexed { rIdx, rList ->
            if (rIdx == row) {
                rList.mapIndexed { cIdx, oldVal -> if (cIdx == col) value else oldVal }
            } else {
                rList
            }
        }
        return DoubleMatrix(rows, cols, updated)
    }

    fun withRowAdded(newRow: List<Double>): DoubleMatrix {
        require(newRow.size == cols) { "Довжина нового рядка має дорівнювати $cols." }
        return DoubleMatrix(rows + 1, cols, data + listOf(newRow))
    }

    fun withRowRemoved(rowIndex: Int): DoubleMatrix {
        require(rowIndex in 0 until rows) { "Некоректний індекс рядка: $rowIndex" }
        val updated = data.filterIndexed { idx, _ -> idx != rowIndex }
        return DoubleMatrix(rows - 1, cols, updated)
    }

    fun withColumnAdded(defaultValue: Double = 0.10): DoubleMatrix {
        val updated = data.map { it + defaultValue }
        return DoubleMatrix(rows, cols + 1, updated)
    }

    fun withColumnRemoved(colIndex: Int): DoubleMatrix {
        require(colIndex in 0 until cols) { "Некоректний індекс стовпця: $colIndex" }
        val updated = data.map { rowList -> rowList.filterIndexed { idx, _ -> idx != colIndex } }
        return DoubleMatrix(rows, cols - 1, updated)
    }

    fun columnMeans(): List<Double> {
        if (rows == 0) return List(cols) { 0.0 }
        return (0 until cols).map { c ->
            (0 until rows).sumOf { r -> data[r][c] } / rows.toDouble()
        }
    }

    fun toList(): List<List<Double>> = data

    companion object {
        fun of(rows: List<List<Double>>): DoubleMatrix {
            val rCount = rows.size
            val cCount = rows.firstOrNull()?.size ?: 0
            return DoubleMatrix(rCount, cCount, rows)
        }
    }
}

/**
 * Форматування дійсного числа з фіксованою кількістю знаків після коми для Wasm/Multiplatform.
 */
fun Double.fmt(decimals: Int = 4): String {
    if (this.isNaN()) return "NaN"
    if (this.isInfinite()) return if (this > 0) "Inf" else "-Inf"
    if (decimals <= 0) return this.roundToLong().toString()

    val factor = 10.0.pow(decimals)
    val scaled = (this * factor).roundToLong()
    val sign = if (scaled < 0) "-" else ""
    val absScaled = kotlin.math.abs(scaled)
    val intPart = absScaled / factor.toLong()
    val fracPart = (absScaled % factor.toLong()).toString().padStart(decimals, '0')
    return "$sign$intPart.$fracPart"
}