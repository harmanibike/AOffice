package com.harmanibike.tataoffice

/** CSV reader/writer with quoted fields, escaped quotes, commas and line breaks. */
object CsvCodec {
    fun parse(source: String): List<List<String>> {
        if (source.isEmpty()) return listOf(listOf(""))
        val rows = mutableListOf<MutableList<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var i = 0
        while (i < source.length) {
            val ch = source[i]
            when {
                quoted && ch == '"' && i + 1 < source.length && source[i + 1] == '"' -> {
                    cell.append('"')
                    i++
                }
                ch == '"' -> quoted = !quoted
                ch == ',' && !quoted -> {
                    row.add(cell.toString())
                    cell.setLength(0)
                }
                (ch == '\n' || ch == '\r') && !quoted -> {
                    row.add(cell.toString())
                    cell.setLength(0)
                    rows.add(row)
                    row = mutableListOf()
                    if (ch == '\r' && i + 1 < source.length && source[i + 1] == '\n') i++
                }
                else -> cell.append(ch)
            }
            i++
        }
        row.add(cell.toString())
        if (row.size > 1 || row[0].isNotEmpty() || rows.isEmpty()) rows.add(row)
        val width = rows.maxOfOrNull { it.size } ?: 1
        return rows.map { current -> current + List((width - current.size).coerceAtLeast(0)) { "" } }
    }

    fun write(rows: List<List<String>>): String = rows.joinToString("\r\n") { row ->
        row.joinToString(",") { value ->
            if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
                "\"" + value.replace("\"", "\"\"") + "\""
            } else value
        }
    }
}
