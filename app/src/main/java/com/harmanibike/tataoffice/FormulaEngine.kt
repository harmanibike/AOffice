package com.harmanibike.tataoffice

/** Small offline formula evaluator for common spreadsheet functions. */
object FormulaEngine {
    fun evaluateCell(rows: List<List<String>>, rowIndex: Int, columnIndex: Int): String? {
        return evaluateCell(rows, rowIndex, columnIndex, mutableSetOf())
    }

    private fun evaluateCell(
        rows: List<List<String>>,
        rowIndex: Int,
        columnIndex: Int,
        visiting: MutableSet<String>
    ): String? {
        val raw = rows.getOrNull(rowIndex)?.getOrNull(columnIndex)?.trim().orEmpty()
        if (!raw.startsWith("=")) return raw.toDoubleOrNull()?.let(::format)
        val key = "$rowIndex:$columnIndex"
        if (!visiting.add(key)) return "#CYCLE"
        val result = try {
            evaluateFormula(raw.drop(1), rows, visiting)
        } catch (_: Exception) {
            null
        }
        visiting.remove(key)
        return result
    }

    private fun evaluateFormula(
        expression: String,
        rows: List<List<String>>,
        visiting: MutableSet<String>
    ): String? {
        val match = Regex("""^([A-Za-z]+)\((.*)\)$""").matchEntire(expression.trim()) ?: return null
        val function = match.groupValues[1].uppercase()
        if (function !in setOf("SUM", "AVERAGE", "MIN", "MAX", "COUNT")) return null
        val values = mutableListOf<Double>()
        val args = splitArguments(match.groupValues[2])
        for (arg in args) {
            val range = Regex("""^([A-Z]+[0-9]+):([A-Z]+[0-9]+)$""", RegexOption.IGNORE_CASE).matchEntire(arg.trim())
            if (range != null) {
                val start = parseReference(range.groupValues[1]) ?: return null
                val end = parseReference(range.groupValues[2]) ?: return null
                val minRow = minOf(start.first, end.first)
                val maxRow = maxOf(start.first, end.first)
                val minCol = minOf(start.second, end.second)
                val maxCol = maxOf(start.second, end.second)
                for (r in minRow..maxRow) for (c in minCol..maxCol) {
                    val value = evaluateCell(rows, r, c, visiting)
                    if (value == "#CYCLE") return "#CYCLE"
                    value?.toDoubleOrNull()?.let(values::add)
                }
            } else {
                val ref = parseReference(arg.trim())
                if (ref != null) {
                    val value = evaluateCell(rows, ref.first, ref.second, visiting)
                    if (value == "#CYCLE") return "#CYCLE"
                    value?.toDoubleOrNull()?.let(values::add)
                } else {
                    arg.trim().toDoubleOrNull()?.let(values::add) ?: return null
                }
            }
        }
        val result = when (function) {
            "SUM" -> values.sum()
            "AVERAGE" -> if (values.isEmpty()) return null else values.average()
            "MIN" -> values.minOrNull() ?: return null
            "MAX" -> values.maxOrNull() ?: return null
            "COUNT" -> values.size.toDouble()
            else -> return null
        }
        return format(result)
    }

    private fun splitArguments(source: String): List<String> {
        if (source.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        var start = 0
        var depth = 0
        source.forEachIndexed { index, char ->
            when (char) {
                '(' -> depth++
                ')' -> depth--
                ',' , ';' -> if (depth == 0) {
                    result.add(source.substring(start, index))
                    start = index + 1
                }
            }
        }
        result.add(source.substring(start))
        return result
    }

    private fun parseReference(reference: String): Pair<Int, Int>? {
        val match = Regex("""^([A-Z]+)([0-9]+)$""", RegexOption.IGNORE_CASE).matchEntire(reference) ?: return null
        var column = 0
        match.groupValues[1].uppercase().forEach { column = column * 26 + (it - 'A' + 1) }
        val row = match.groupValues[2].toIntOrNull()?.minus(1) ?: return null
        if (row < 0 || column < 1) return null
        return row to (column - 1)
    }

    private fun format(value: Double): String {
        if (!value.isFinite()) return "#NUM!"
        return if (value == value.toLong().toDouble()) value.toLong().toString()
        else value.toString().trimEnd('0').trimEnd('.')
    }
}
