package com.harmanibike.tataoffice

/** Small offline formula evaluator for common spreadsheet functions. */
object FormulaEngine {
    /**
     * Evaluates dynamic-array formulas into a rectangular result.
     * The worksheet UI can consume this independently from the legacy scalar cell API.
     */
    fun evaluateArrayFormula(formula: String, rows: List<List<String>>): List<List<String>>? {
        val expression = formula.trim().removePrefix("=")
        val match = Regex("""^([A-Za-z.]+)\\((.*)\\)$""").matchEntire(expression) ?: return null
        val function = match.groupValues[1].uppercase()
        val args = splitArguments(match.groupValues[2])
        val visiting = mutableSetOf<String>()

        fun rangeValues(source: String): List<List<String>>? {
            val cells = parseRange(source.trim()) ?: return null
            val minRow = cells.minOf { it.first }
            val maxRow = cells.maxOf { it.first }
            val minCol = cells.minOf { it.second }
            val maxCol = cells.maxOf { it.second }
            return (minRow..maxRow).map { r ->
                (minCol..maxCol).map { c -> evaluateCell(rows, r, c, visiting).orEmpty() }
            }
        }
        fun scalar(index: Int, default: String? = null): String? =
            args.getOrNull(index)?.let { resolveArgument(it, rows, visiting) } ?: default

        return when (function) {
            "SEQUENCE" -> {
                if (args.size !in 1..4) return null
                val rowCount = scalar(0)?.toIntOrNull() ?: return null
                val columnCount = scalar(1, "1")?.toIntOrNull() ?: return null
                val start = scalar(2, "1")?.toDoubleOrNull() ?: return null
                val step = scalar(3, "1")?.toDoubleOrNull() ?: return null
                if (rowCount !in 1..1000 || columnCount !in 1..1000 || rowCount * columnCount > 10000) return null
                (0 until rowCount).map { r ->
                    (0 until columnCount).map { c -> format(start + (r * columnCount + c) * step) }
                }
            }
            "UNIQUE" -> {
                if (args.size !in 1..3) return null
                val source = rangeValues(args[0]) ?: return null
                val byColumn = scalar(1, "FALSE")?.let(::truthValue) == true
                val exactlyOnce = scalar(2, "FALSE")?.let(::truthValue) == true
                val vectors = if (byColumn) source.firstOrNull().orEmpty().indices.map { c -> source.map { it[c] } }
                    else source
                val counts = vectors.groupingBy { it }.eachCount()
                val selected = vectors.distinct().filter { !exactlyOnce || counts[it] == 1 }
                if (byColumn) listOf(selected.flatMap { it }) else selected
            }
            "SORT" -> {
                if (args.size !in 1..4) return null
                val source = rangeValues(args[0]) ?: return null
                val sortIndex = scalar(1, "1")?.toIntOrNull() ?: return null
                val order = scalar(2, "1")?.toIntOrNull() ?: return null
                val byColumn = scalar(3, "FALSE")?.let(::truthValue) == true
                if (sortIndex < 1 || order !in setOf(1, -1)) return null
                if (byColumn) {
                    if (sortIndex > source.size) return null
                    val columns = source.firstOrNull()?.indices?.map { c -> source.map { it[c] } }.orEmpty()
                    val sorted = columns.sortedWith(compareBy<List<String>> { it[sortIndex - 1].toDoubleOrNull() ?: Double.NaN }.thenBy { it[sortIndex - 1] })
                    val ordered = if (order == 1) sorted else sorted.reversed()
                    source.indices.map { r -> ordered.map { it[r] } }
                } else {
                    if (sortIndex > (source.firstOrNull()?.size ?: 0)) return null
                    val sorted = source.sortedWith(compareBy<List<String>> { it[sortIndex - 1].toDoubleOrNull() ?: Double.NaN }.thenBy { it[sortIndex - 1] })
                    if (order == 1) sorted else sorted.reversed()
                }
            }
            "FILTER" -> {
                if (args.size !in 2..3) return null
                val source = rangeValues(args[0]) ?: return null
                val include = rangeValues(args[1])?.flatten() ?: return null
                if (include.size != source.size) return null
                val filtered = source.filterIndexed { index, _ -> truthValue(include[index]) == true }
                if (filtered.isNotEmpty()) filtered
                else scalar(2)?.let { listOf(listOf(it)) }
            }
            else -> null
        }
    }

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
        if (!raw.startsWith("=")) return raw.toDoubleOrNull()?.let(::format) ?: raw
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
        val match = Regex("""^([A-Za-z.]+)\((.*)\)$""").matchEntire(expression.trim()) ?: return evaluateArithmetic(expression, rows, visiting)
        val function = match.groupValues[1].uppercase()
        val args = splitArguments(match.groupValues[2])


        if (function == "ADDRESS") {
            if (args.size !in 2..5) return null
            val row = resolveArgument(args[0], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
            val column = resolveArgument(args[1], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
            val absMode = args.getOrNull(2)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() } ?: 1
            val a1 = args.getOrNull(3)?.let { truthValue(resolveArgument(it, rows, visiting).orEmpty()) } ?: true
            val sheet = args.getOrNull(4)?.let { resolveArgument(it, rows, visiting) }
            if (row < 1 || column < 1 || absMode !in 1..4 || a1 == null) return "#VALUE!"
            fun columnName(index: Int): String {
                var n = index
                var name = ""
                while (n > 0) { val digit = (n - 1) % 26; name = ('A' + digit) + name; n = (n - 1) / 26 }
                return name
            }
            val reference = if (a1) {
                val col = columnName(column)
                when (absMode) { 1 -> "$" + col + "$" + row; 2 -> col + "$" + row; 3 -> "$" + col + row; else -> col + row }
            } else {
                val r = if (absMode == 1 || absMode == 2) "R$row" else "R[$row]"
                val c = if (absMode == 1 || absMode == 3) "C$column" else "C[$column]"
                r + c
            }
            val prefix = sheet?.let { "'" + it.replace("'", "''") + "'!" }.orEmpty()
            return prefix + reference
        }
        if (function == "INDIRECT") {
            if (args.size !in 1..2) return null
            val referenceText = resolveArgument(args[0], rows, visiting)?.trim() ?: return "#REF!"
            val a1 = args.getOrNull(1)?.let { truthValue(resolveArgument(it, rows, visiting).orEmpty()) } ?: true
            if (a1 != true) return "#REF!"
            val reference = parseReference(referenceText) ?: return "#REF!"
            return evaluateCell(rows, reference.first, reference.second, visiting) ?: ""
        }
        if (function == "CHOOSE") {
            if (args.size < 2) return null
            val index = resolveArgument(args[0], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
            if (index < 1 || index >= args.size) return "#VALUE!"
            return resolveArgument(args[index], rows, visiting)
        }
        if (function in setOf("ROWS", "COLUMNS")) {
            if (args.size != 1) return null
            val cells = parseRange(args[0]) ?: return "#VALUE!"
            val rowCount = cells.maxOf { it.first } - cells.minOf { it.first } + 1
            val columnCount = cells.maxOf { it.second } - cells.minOf { it.second } + 1
            return (if (function == "ROWS") rowCount else columnCount).toString()
        }
        if (function in setOf("ROW", "COLUMN")) {
            if (args.size > 1) return null
            val reference = if (args.isEmpty()) null else parseReference(args[0].trim())
            val cells = if (args.isEmpty()) null else parseRange(args[0])
            if (args.isNotEmpty() && reference == null && cells == null) return "#REF!"
            val coordinate = reference ?: cells?.firstOrNull()
            if (coordinate == null) return "#VALUE!"
            return (if (function == "ROW") coordinate.first + 1 else coordinate.second + 1).toString()
        }
        if (function == "XMATCH") {
            if (args.size !in 2..4) return null
            val lookup = resolveArgument(args[0], rows, visiting) ?: return "#VALUE!"
            val cells = parseRange(args[1]) ?: return "#VALUE!"
            val matchMode = args.getOrNull(2)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() } ?: 0
            val searchMode = args.getOrNull(3)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() } ?: 1
            if (matchMode !in -1..2 || searchMode !in setOf(1, -1, 2, -2)) return "#VALUE!"
            val values = cells.map { (r, c) -> evaluateCell(rows, r, c, visiting).orEmpty() }
            val indices = if (searchMode == -1 || searchMode == -2) values.indices.reversed() else values.indices
            fun wildcardMatch(pattern: String, value: String): Boolean {
                val regex = pattern.map { ch ->
                    when (ch) { '*' -> ".*"; '?' -> "."; '~' -> "\\\\~"; else -> Regex.escape(ch.toString()) }
                }.joinToString("")
                return Regex("^$regex$", RegexOption.IGNORE_CASE).matches(value)
            }
            val exact = if (matchMode == 2) {
                indices.firstOrNull { wildcardMatch(lookup, values[it]) }
            } else {
                indices.firstOrNull { lookupEquals(values[it], lookup) }
            }
            if (exact != null) return (exact + 1).toString()
            if (matchMode == 0 || matchMode == 2) return "#N/A"
            var best: Int? = null
            for (i in values.indices) {
                val comparison = compareLookup(values[i], lookup)
                val qualifies = if (matchMode == -1) comparison <= 0 else comparison >= 0
                if (!qualifies) continue
                val currentBest = best
                if (currentBest == null) {
                    best = i
                } else {
                    val relative = compareLookup(values[i], values[currentBest])
                    if ((matchMode == -1 && relative > 0) || (matchMode == 1 && relative < 0)) best = i
                }
            }
            return best?.let { (it + 1).toString() } ?: "#N/A"
        }
        if (function == "INDEX") {
            if (args.size !in 2..3) return null
            val cells = parseRange(args[0]) ?: return "#REF!"
            val rowNum = resolveArgument(args[1], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
            val colNum = args.getOrNull(2)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() } ?: 1
            if (rowNum < 1 || colNum < 1) return "#REF!"
            val minRow = cells.minOf { it.first }; val minCol = cells.minOf { it.second }
            val height = cells.maxOf { it.first } - minRow + 1
            val width = cells.maxOf { it.second } - minCol + 1
            if (rowNum > height || colNum > width) return "#REF!"
            return evaluateCell(rows, minRow + rowNum - 1, minCol + colNum - 1, visiting) ?: ""
        }
        if (function == "MATCH") {
            if (args.size !in 2..3) return null
            val lookup = resolveArgument(args[0], rows, visiting) ?: return null
            val cells = parseRange(args[1]) ?: return "#REF!"
            val mode = args.getOrNull(2)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() } ?: 1
            val indexed = cells.mapIndexed { index, p -> index to evaluateCell(rows, p.first, p.second, visiting).orEmpty() }
            val found = when (mode) {
                0 -> indexed.firstOrNull { lookupEquals(it.second, lookup) }
                1 -> indexed.filter { (_, value) -> compareLookup(value, lookup) <= 0 }.maxByOrNull { it.first }
                -1 -> indexed.filter { (_, value) -> compareLookup(value, lookup) >= 0 }.minByOrNull { it.first }
                else -> return "#VALUE!"
            } ?: return "#N/A"
            return (found.first + 1).toString()
        }
        if (function in setOf("DATE", "DAY", "MONTH", "YEAR", "TODAY", "NOW", "DATEDIF", "EDATE", "EOMONTH", "WEEKDAY", "NETWORKDAYS", "WORKDAY", "DATEVALUE", "TIME", "TIMEVALUE", "HOUR", "MINUTE", "SECOND")) {
            val today = java.time.LocalDate.now()
            fun serial(date: java.time.LocalDate): Long = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.of(1899, 12, 30), date)
            fun dateArg(arg: String): java.time.LocalDate? {
                val value = resolveArgument(arg, rows, visiting) ?: return null
                val number = value.toDoubleOrNull()
                return if (number != null) java.time.LocalDate.of(1899, 12, 30).plusDays(number.toLong())
                else try { java.time.LocalDate.parse(value) } catch (_: Exception) { null }
            }
            fun holidayDates(arg: String): Set<java.time.LocalDate> {
                val cells = parseRange(arg) ?: return setOfNotNull(dateArg(arg))
                return cells.mapNotNull { (row, col) ->
                    val value = evaluateCell(rows, row, col, visiting) ?: return@mapNotNull null
                    val serialValue = value.toDoubleOrNull()
                    if (serialValue != null) java.time.LocalDate.of(1899, 12, 30).plusDays(serialValue.toLong())
                    else try { java.time.LocalDate.parse(value) } catch (_: Exception) { null }
                }.toSet()
            }
            fun isWorkday(date: java.time.LocalDate, holidays: Set<java.time.LocalDate>) =
                date.dayOfWeek.value <= 5 && date !in holidays
            fun timeFraction(arg: String): Double? {
                val value = resolveArgument(arg, rows, visiting) ?: return null
                value.toDoubleOrNull()?.let { return it - kotlin.math.floor(it) }
                return try {
                    val time = java.time.LocalTime.parse(value)
                    time.toSecondOfDay() / 86400.0
                } catch (_: Exception) { null }
            }
            fun clockParts(fraction: Double): java.time.LocalTime {
                val seconds = (fraction * 86400.0).toLong().coerceIn(0, 86399)
                return java.time.LocalTime.ofSecondOfDay(seconds)
            }
            return when (function) {
                "TODAY" -> if (args.isEmpty()) serial(today).toString() else null
                "NOW" -> if (args.isEmpty()) format(serial(today) + java.time.LocalTime.now().toSecondOfDay() / 86400.0) else null
                "DATEVALUE" -> {
                    if (args.size != 1) return null
                    val date = dateArg(args[0]) ?: return "#VALUE!"
                    serial(date).toString()
                }
                "TIME" -> {
                    if (args.size != 3) return null
                    val hour = resolveArgument(args[0], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    val minute = resolveArgument(args[1], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    val second = resolveArgument(args[2], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    if (hour < 0 || minute < 0 || second < 0) return "#NUM!"
                    val total = ((hour.toLong() * 3600L + minute.toLong() * 60L + second.toLong()) % 86400L)
                    format(total / 86400.0)
                }
                "TIMEVALUE" -> {
                    if (args.size != 1) return null
                    timeFraction(args[0])?.let(::format) ?: "#VALUE!"
                }
                "HOUR", "MINUTE", "SECOND" -> {
                    if (args.size != 1) return null
                    val fraction = timeFraction(args[0]) ?: return "#VALUE!"
                    val time = clockParts(fraction)
                    when (function) {
                        "HOUR" -> time.hour.toString()
                        "MINUTE" -> time.minute.toString()
                        else -> time.second.toString()
                    }
                }
                "DATE" -> {
                    if (args.size != 3) return null
                    val y = resolveArgument(args[0], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    val m = resolveArgument(args[1], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    val d = resolveArgument(args[2], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    serial(java.time.LocalDate.of(y, 1, 1).plusMonths((m - 1).toLong()).plusDays((d - 1).toLong())).toString()
                }
                "EDATE", "EOMONTH" -> {
                    if (args.size != 2) return null
                    val date = dateArg(args[0]) ?: return "#VALUE!"
                    val months = resolveArgument(args[1], rows, visiting)?.toLongOrNull() ?: return "#VALUE!"
                    val shifted = if (function == "EDATE") date.plusMonths(months)
                        else date.plusMonths(months).withDayOfMonth(1).plusMonths(1).minusDays(1)
                    serial(shifted).toString()
                }
                "WEEKDAY" -> {
                    if (args.size !in 1..2) return null
                    val date = dateArg(args[0]) ?: return "#VALUE!"
                    val returnType = args.getOrNull(1)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() } ?: 1
                    when (returnType) {
                        1 -> (date.dayOfWeek.value % 7 + 1).toString()
                        2 -> date.dayOfWeek.value.toString()
                        3 -> (date.dayOfWeek.value - 1).toString()
                        else -> "#NUM!"
                    }
                }
                "NETWORKDAYS" -> {
                    if (args.size !in 2..3) return null
                    val start = dateArg(args[0]) ?: return "#VALUE!"
                    val end = dateArg(args[1]) ?: return "#VALUE!"
                    val holidays = args.getOrNull(2)?.let(::holidayDates).orEmpty()
                    val direction = if (end.isBefore(start)) -1 else 1
                    var date = if (direction > 0) start else end
                    val last = if (direction > 0) end else start
                    var count = 0
                    while (!date.isAfter(last)) {
                        if (isWorkday(date, holidays)) count++
                        date = date.plusDays(1)
                    }
                    (count * direction).toString()
                }
                "WORKDAY" -> {
                    if (args.size !in 2..3) return null
                    var date = dateArg(args[0]) ?: return "#VALUE!"
                    var remaining = resolveArgument(args[1], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    val holidays = args.getOrNull(2)?.let(::holidayDates).orEmpty()
                    val direction = if (remaining < 0) -1L else 1L
                    while (remaining != 0) {
                        date = date.plusDays(direction)
                        if (isWorkday(date, holidays)) remaining -= direction.toInt()
                    }
                    serial(date).toString()
                }
                "DATEDIF" -> {
                    if (args.size != 3) return null
                    val start = dateArg(args[0]) ?: return "#VALUE!"
                    val end = dateArg(args[1]) ?: return "#VALUE!"
                    val unit = resolveArgument(args[2], rows, visiting)?.uppercase() ?: return null
                    if (end.isBefore(start)) return "#NUM!"
                    val months = java.time.temporal.ChronoUnit.MONTHS.between(start, end)
                    when (unit) {
                        "D" -> java.time.temporal.ChronoUnit.DAYS.between(start, end).toString()
                        "M" -> months.toString()
                        "Y" -> java.time.temporal.ChronoUnit.YEARS.between(start, end).toString()
                        "YM" -> (months % 12).toString()
                        else -> "#VALUE!"
                    }
                }
                else -> {
                    if (args.size != 1) return null
                    val date = dateArg(args[0]) ?: return "#VALUE!"
                    when (function) { "DAY" -> date.dayOfMonth.toString(); "MONTH" -> date.monthValue.toString(); else -> date.year.toString() }
                }
            }
        }
        if (function in setOf("TEXTJOIN", "CONCAT", "CONCATENATE", "EXACT", "PROPER", "REPT", "CLEAN", "CHAR", "CODE")) {
            fun valuesOf(argument: String): List<String> {
                val range = parseRange(argument)
                return if (range != null) range.map { (r, c) -> evaluateCell(rows, r, c, visiting).orEmpty() }
                    else listOf(resolveArgument(argument, rows, visiting).orEmpty())
            }
            return when (function) {
                "TEXTJOIN" -> {
                    if (args.size < 3) return "#VALUE!"
                    val delimiter = resolveArgument(args[0], rows, visiting) ?: return "#VALUE!"
                    val ignoreEmpty = truthValue(resolveArgument(args[1], rows, visiting).orEmpty()) ?: return "#VALUE!"
                    val values = args.drop(2).flatMap(::valuesOf).filter { !ignoreEmpty || it.isNotEmpty() }
                    values.joinToString(delimiter)
                }
                "CONCAT", "CONCATENATE" -> {
                    if (args.isEmpty()) return "#VALUE!"
                    args.flatMap(::valuesOf).joinToString("")
                }
                "EXACT" -> {
                    if (args.size != 2) return "#VALUE!"
                    if (resolveArgument(args[0], rows, visiting).orEmpty() == resolveArgument(args[1], rows, visiting).orEmpty()) "TRUE" else "FALSE"
                }
                "PROPER" -> {
                    if (args.size != 1) return "#VALUE!"
                    val value = resolveArgument(args[0], rows, visiting).orEmpty()
                    var startWord = true
                    buildString {
                        value.forEach { ch ->
                            append(if (startWord) ch.uppercaseChar() else ch.lowercaseChar())
                            startWord = !ch.isLetterOrDigit()
                        }
                    }
                }
                "REPT" -> {
                    if (args.size != 2) return "#VALUE!"
                    val value = resolveArgument(args[0], rows, visiting).orEmpty()
                    val count = resolveArgument(args[1], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    if (count < 0 || value.length.toLong() * count > 32767) return "#VALUE!"
                    value.repeat(count)
                }
                "CLEAN" -> {
                    if (args.size != 1) return "#VALUE!"
                    resolveArgument(args[0], rows, visiting).orEmpty().filter { it.code >= 32 }
                }
                "CHAR" -> {
                    if (args.size != 1) return "#VALUE!"
                    val value = resolveArgument(args[0], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    if (value !in 1..255) return "#VALUE!"
                    value.toChar().toString()
                }
                "CODE" -> {
                    if (args.size != 1) return "#VALUE!"
                    resolveArgument(args[0], rows, visiting)?.firstOrNull()?.code?.toString() ?: "#VALUE!"
                }
                else -> "#VALUE!"
            }
        }
        if (function in setOf("MID", "FIND", "SEARCH", "SUBSTITUTE", "REPLACE", "VALUE")) {
            val values = args.map { resolveArgument(it, rows, visiting) ?: return null }
            return when (function) {
                "MID" -> {
                    if (values.size != 3) return null
                    val start = values[1].toIntOrNull() ?: return "#VALUE!"
                    val count = values[2].toIntOrNull() ?: return "#VALUE!"
                    if (start < 1 || count < 0) return "#VALUE!"
                    values[0].drop(start - 1).take(count)
                }
                "FIND", "SEARCH" -> {
                    if (values.size !in 2..3) return null
                    val start = values.getOrElse(2) { "1" }.toIntOrNull() ?: return "#VALUE!"
                    if (start < 1 || start > values[0].length + 1) return "#VALUE!"
                    val part = values[0].drop(start - 1)
                    val index = if (function == "FIND") part.indexOf(values[1]) else part.indexOf(values[1], ignoreCase = true)
                    if (index < 0) "#VALUE!" else (index + start).toString()
                }
                "SUBSTITUTE" -> {
                    if (values.size !in 3..4) return null
                    if (values.size == 3) values[0].replace(values[1], values[2]) else {
                        val occurrence = values[3].toIntOrNull() ?: return "#VALUE!"
                        var count = 0
                        Regex(Regex.escape(values[1])).replace(values[0]) { count++; if (count == occurrence) values[2] else it.value }
                    }
                }
                "REPLACE" -> {
                    if (values.size != 4) return null
                    val start = values[1].toIntOrNull() ?: return "#VALUE!"
                    val count = values[2].toIntOrNull() ?: return "#VALUE!"
                    if (start < 1 || count < 0) return "#VALUE!"
                    values[0].take(start - 1) + values[3] + values[0].drop((start - 1 + count).coerceAtMost(values[0].length))
                }
                "VALUE" -> if (values.size == 1) values[0].replace(",", ".").toDoubleOrNull()?.let(::format) ?: "#VALUE!" else null
                else -> null
            }
        }
        if (function in setOf("DSUM", "DCOUNT", "DCOUNTA", "DAVERAGE", "DMAX", "DMIN", "DGET")) {
            if (args.size != 3) return "#VALUE!"
            val database = parseRange(args[0]) ?: return "#VALUE!"
            val criteria = parseRange(args[2]) ?: return "#VALUE!"
            val dbMinRow = database.minOf { it.first }
            val dbMaxRow = database.maxOf { it.first }
            val dbMinCol = database.minOf { it.second }
            val dbMaxCol = database.maxOf { it.second }
            val dbWidth = dbMaxCol - dbMinCol + 1
            val headers = (dbMinCol..dbMaxCol).map { c ->
                evaluateCell(rows, dbMinRow, c, visiting).orEmpty()
            }
            val fieldText = resolveArgument(args[1], rows, visiting)?.trim().orEmpty()
            val fieldIndex = fieldText.toIntOrNull()?.minus(1)
                ?: headers.indexOfFirst { it.equals(fieldText, ignoreCase = true) }
            if (fieldIndex !in 0 until dbWidth) return "#VALUE!"
            val criteriaMinRow = criteria.minOf { it.first }
            val criteriaMaxRow = criteria.maxOf { it.first }
            val criteriaMinCol = criteria.minOf { it.second }
            val criteriaMaxCol = criteria.maxOf { it.second }
            val criteriaHeaders = (criteriaMinCol..criteriaMaxCol).map { c ->
                evaluateCell(rows, criteriaMinRow, c, visiting).orEmpty()
            }
            val criteriaColumns = criteriaHeaders.map { header ->
                headers.indexOfFirst { it.equals(header, ignoreCase = true) }
            }
            if (criteriaColumns.any { it < 0 }) return "#VALUE!"
            fun matchesRecord(recordRow: Int): Boolean {
                for (criteriaRow in criteriaMinRow + 1..criteriaMaxRow) {
                    var rowMatches = true
                    for (offset in criteriaHeaders.indices) {
                        val criterion = evaluateCell(rows, criteriaRow, criteriaMinCol + offset, visiting).orEmpty()
                        if (criterion.isEmpty()) continue
                        val dbColumn = dbMinCol + criteriaColumns[offset]
                        val actual = evaluateCell(rows, recordRow, dbColumn, visiting).orEmpty()
                        if (!matchesCriteria(actual, criterion)) { rowMatches = false; break }
                    }
                    if (rowMatches) return true
                }
                return false
            }
            val matchedRows = (dbMinRow + 1..dbMaxRow).filter(::matchesRecord)
            val values = matchedRows.map { row ->
                evaluateCell(rows, row, dbMinCol + fieldIndex, visiting).orEmpty()
            }
            return when (function) {
                "DCOUNT" -> values.count { it.toDoubleOrNull() != null }.toString()
                "DCOUNTA" -> values.count { it.isNotEmpty() }.toString()
                "DSUM" -> format(values.mapNotNull { it.toDoubleOrNull() }.sum())
                "DAVERAGE" -> {
                    val numbers = values.mapNotNull { it.toDoubleOrNull() }
                    if (numbers.isEmpty()) "#DIV/0!" else format(numbers.average())
                }
                "DMAX" -> values.mapNotNull { it.toDoubleOrNull() }.maxOrNull()?.let(::format) ?: "0"
                "DMIN" -> values.mapNotNull { it.toDoubleOrNull() }.minOrNull()?.let(::format) ?: "0"
                "DGET" -> {
                    if (values.size != 1) "#NUM!"
                    else values.first()
                }
                else -> "#VALUE!"
            }
        }
        if (function == "LOOKUP") {
            if (args.size !in 2..3) return null
            val lookup = resolveArgument(args[0], rows, visiting) ?: return "#N/A"
            val lookupCells = parseRange(args[1]) ?: return "#VALUE!"
            val resultCells = if (args.size == 3) parseRange(args[2]) ?: return "#VALUE!" else lookupCells
            if (lookupCells.size != resultCells.size) return "#VALUE!"
            var bestIndex = -1
            for (i in lookupCells.indices) {
                val (row, column) = lookupCells[i]
                val value = evaluateCell(rows, row, column, visiting).orEmpty()
                if (compareLookup(value, lookup) <= 0) bestIndex = i
            }
            if (bestIndex < 0) return "#N/A"
            val (resultRow, resultColumn) = resultCells[bestIndex]
            return evaluateCell(rows, resultRow, resultColumn, visiting) ?: ""
        }
        if (function in setOf("VLOOKUP", "HLOOKUP")) {
            if (args.size !in 3..4) return null
            val lookup = resolveArgument(args[0], rows, visiting) ?: return null
            val table = parseRange(args[1]) ?: return null
            val index = resolveArgument(args[2], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
            if (index < 1) return "#REF!"
            val exact = args.getOrNull(3)?.let { resolveArgument(it, rows, visiting)?.uppercase() !in setOf("TRUE", "1") } ?: false
            val minRow = table.minOf { it.first }
            val maxRow = table.maxOf { it.first }
            val minCol = table.minOf { it.second }
            val maxCol = table.maxOf { it.second }
            val height = maxRow - minRow + 1
            val width = maxCol - minCol + 1
            val vertical = function == "VLOOKUP"
            if ((vertical && index > width) || (!vertical && index > height)) return "#REF!"
            val candidates = if (vertical) (minRow..maxRow).map { r -> r to minCol }
                else (minCol..maxCol).map { c -> minRow to c }
            val found = candidates.firstOrNull { (r, c) ->
                val actual = evaluateCell(rows, r, c, visiting).orEmpty()
                lookupEquals(actual, lookup)
            } ?: if (!exact) {
                candidates.lastOrNull { (r, c) ->
                    val actual = evaluateCell(rows, r, c, visiting).orEmpty()
                    val a = actual.toDoubleOrNull()
                    val b = lookup.toDoubleOrNull()
                    a != null && b != null && a <= b
                }
            } else null
            if (found == null) return "#N/A"
            val target = if (vertical) found.first to (minCol + index - 1) else (minRow + index - 1) to found.second
            return evaluateCell(rows, target.first, target.second, visiting) ?: ""
        }
        if (function == "XLOOKUP") {
            if (args.size !in 3..6) return null
            val lookup = resolveArgument(args[0], rows, visiting) ?: return "#VALUE!"
            val lookupCells = parseRange(args[1]) ?: return "#VALUE!"
            val returnCells = parseRange(args[2]) ?: return "#VALUE!"
            if (lookupCells.size != returnCells.size) return "#VALUE!"
            val matchMode = args.getOrNull(4)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() } ?: 0
            val searchMode = args.getOrNull(5)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() } ?: 1
            if (matchMode !in setOf(-1, 0, 1, 2) || searchMode !in setOf(1, -1, 2, -2)) return "#VALUE!"
            val indices = if (searchMode == -1 || searchMode == -2) lookupCells.indices.reversed() else lookupCells.indices
            val lookupValues = lookupCells.map { p -> evaluateCell(rows, p.first, p.second, visiting).orEmpty() }
            fun wildcardMatch(pattern: String, value: String): Boolean {
                val regex = pattern.map { ch ->
                    when (ch) { '*' -> ".*"; '?' -> "."; '~' -> "\\\\~"; else -> Regex.escape(ch.toString()) }
                }.joinToString("")
                return Regex("^$regex$", RegexOption.IGNORE_CASE).matches(value)
            }
            var foundIndex = indices.firstOrNull { i ->
                if (matchMode == 2) wildcardMatch(lookup, lookupValues[i])
                else lookupEquals(lookupValues[i], lookup)
            }
            if (foundIndex == null && matchMode in setOf(-1, 1)) {
                for (i in lookupValues.indices) {
                    val comparison = compareLookup(lookupValues[i], lookup)
                    val qualifies = if (matchMode == -1) comparison <= 0 else comparison >= 0
                    if (!qualifies) continue
                    val current = foundIndex
                    if (current == null) foundIndex = i
                    else {
                        val relative = compareLookup(lookupValues[i], lookupValues[current])
                        if ((matchMode == -1 && relative > 0) || (matchMode == 1 && relative < 0)) foundIndex = i
                    }
                }
            }
            if (foundIndex == null) return args.getOrNull(3)?.let { resolveArgument(it, rows, visiting) } ?: "#N/A"
            val target = returnCells[foundIndex]
            return evaluateCell(rows, target.first, target.second, visiting) ?: ""
        }
        if (function == "IFS") {
            if (args.size < 2) return null
            var index = 0
            while (index + 1 < args.size) {
                val condition = evaluateCondition(args[index], rows, visiting)
                    ?: resolveArgument(args[index], rows, visiting)?.let(::truthValue)
                    ?: return "#VALUE!"
                if (condition) return resolveArgument(args[index + 1], rows, visiting)
                index += 2
            }
            return if (index < args.size) resolveArgument(args[index], rows, visiting) else "#N/A"
        }
        if (function == "SWITCH") {
            if (args.size < 3) return null
            val expressionValue = resolveArgument(args[0], rows, visiting) ?: return null
            var index = 1
            while (index + 1 < args.size) {
                val candidate = resolveArgument(args[index], rows, visiting) ?: return null
                if (lookupEquals(expressionValue, candidate)) return resolveArgument(args[index + 1], rows, visiting)
                index += 2
            }
            return if (index < args.size) resolveArgument(args[index], rows, visiting) else "#N/A"
        }
        if (function == "IFNA") {
            if (args.size != 2) return null
            val primary = resolveArgument(args[0], rows, visiting)
            return if (primary == null || primary == "#N/A") resolveArgument(args[1], rows, visiting) else primary
        }
        if (function == "IF") {
            if (args.size !in 2..3) return null
            val condition = evaluateCondition(args[0], rows, visiting)
                ?: resolveArgument(args[0], rows, visiting)?.let(::truthValue)
                ?: return "#VALUE!"
            val selected = if (condition) args[1] else args.getOrElse(2) { "FALSE" }
            return resolveArgument(selected, rows, visiting)
        }
        if (function == "IFERROR") {
            if (args.size != 2) return null
            val primary = resolveArgument(args[0], rows, visiting)
            return if (primary == null || primary.startsWith("#")) resolveArgument(args[1], rows, visiting) else primary
        }
        if (function in setOf("CONCAT", "CONCATENATE", "LEN", "UPPER", "LOWER", "TRIM", "LEFT", "RIGHT")) {
            val values = args.map { resolveArgument(it, rows, visiting) ?: return null }
            return when (function) {
                "CONCAT", "CONCATENATE" -> values.joinToString("")
                "LEN" -> if (values.size == 1) values[0].length.toString() else null
                "UPPER" -> if (values.size == 1) values[0].uppercase() else null
                "LOWER" -> if (values.size == 1) values[0].lowercase() else null
                "TRIM" -> if (values.size == 1) values[0].trim().replace(Regex("\\s+"), " ") else null
                "LEFT" -> if (values.size in 1..2) values[0].take(values.getOrElse(1) { "1" }.toIntOrNull()?.coerceAtLeast(0) ?: return null) else null
                "RIGHT" -> if (values.size in 1..2) values[0].takeLast(values.getOrElse(1) { "1" }.toIntOrNull()?.coerceAtLeast(0) ?: return null) else null
                else -> null
            }
        }
        if (function in setOf("AND", "OR", "NOT")) {
            val values = args.map { argument ->
                val condition = evaluateCondition(argument, rows, visiting)
                if (condition != null) condition.toString().uppercase()
                else resolveArgument(argument, rows, visiting) ?: return null
            }
            fun truth(value: String): Boolean? = when (value.trim().uppercase()) {
                "TRUE" -> true
                "FALSE", "" -> false
                else -> value.toDoubleOrNull()?.let { it != 0.0 }
            }
            val flags = values.map { truth(it) ?: return null }
            return when (function) {
                "AND" -> if (flags.isNotEmpty() && flags.all { it }) "TRUE" else "FALSE"
                "OR" -> if (flags.any { it }) "TRUE" else "FALSE"
                "NOT" -> if (flags.size == 1 && !flags[0]) "TRUE" else if (flags.size == 1) "FALSE" else return null
                else -> null
            }
        }
        if (function == "COUNTBLANK") {
            if (args.size != 1) return null
            val cells = parseRange(args[0]) ?: return null
            return cells.count { (r, c) -> evaluateCell(rows, r, c, visiting).isNullOrBlank() }.toString()
        }
        if (function == "SUMPRODUCT") {
            if (args.isEmpty()) return null
            val ranges = args.map { parseRange(it) ?: return null }
            if (ranges.any { it.size != ranges.first().size }) return null
            var total = 0.0
            for (index in ranges.first().indices) {
                var product = 1.0
                for (range in ranges) {
                    val (r, c) = range[index]
                    product *= evaluateCell(rows, r, c, visiting)?.toDoubleOrNull() ?: 0.0
                }
                total += product
            }
            return format(total)
        }
        if (function in setOf("COUNTIFS", "SUMIFS", "AVERAGEIFS", "MAXIFS", "MINIFS")) {
            val isCount = function == "COUNTIFS"
            if ((isCount && (args.size < 2 || args.size % 2 != 0)) ||
                (!isCount && (args.size < 3 || args.size % 2 != 1))) return null

            val valueCells = if (isCount) null else parseRange(args[0]) ?: return "#REF!"
            val criteriaStart = if (isCount) 0 else 1
            val criteriaRanges = mutableListOf<List<Pair<Int, Int>>>()
            val criteriaValues = mutableListOf<String>()
            var argumentIndex = criteriaStart
            while (argumentIndex < args.size) {
                criteriaRanges.add(parseRange(args[argumentIndex]) ?: return "#REF!")
                criteriaValues.add(resolveArgument(args[argumentIndex + 1], rows, visiting) ?: return null)
                argumentIndex += 2
            }

            val expectedSize = criteriaRanges.first().size
            if (criteriaRanges.any { it.size != expectedSize } ||
                (valueCells != null && valueCells.size != expectedSize)) return "#VALUE!"

            val matchingIndices = (0 until expectedSize).filter { index ->
                criteriaRanges.indices.all { criteriaIndex ->
                    val (row, column) = criteriaRanges[criteriaIndex][index]
                    val actual = evaluateCell(rows, row, column, visiting).orEmpty()
                    matchesCriteria(actual, criteriaValues[criteriaIndex])
                }
            }
            if (isCount) return matchingIndices.size.toString()

            val matchingNumbers = matchingIndices.mapNotNull { index ->
                val (row, column) = valueCells!![index]
                evaluateCell(rows, row, column, visiting)?.toDoubleOrNull()
            }
            return when (function) {
                "SUMIFS" -> format(matchingNumbers.sum())
                "AVERAGEIFS" -> if (matchingNumbers.isEmpty()) "#DIV/0!" else format(matchingNumbers.average())
                "MAXIFS" -> matchingNumbers.maxOrNull()?.let(::format) ?: "0"
                "MINIFS" -> matchingNumbers.minOrNull()?.let(::format) ?: "0"
                else -> null
            }
        }
        if (function in setOf("COUNTIF", "SUMIF", "AVERAGEIF")) {
            if (args.size !in 2..3 || (function != "COUNTIF" && args.size == 3 && parseRange(args[0]) == null)) return null
            val criteriaCells = parseRange(args[0]) ?: return null
            val criteria = resolveArgument(args[1], rows, visiting) ?: return null
            val sumCells = if (function == "COUNTIF" || args.size == 2) criteriaCells else parseRange(args[2]) ?: return null
            if (function != "COUNTIF" && sumCells.size != criteriaCells.size) return null
            val matched = criteriaCells.indices.filter { index ->
                val coordinate = criteriaCells[index]
                val actual = evaluateCell(rows, coordinate.first, coordinate.second, visiting).orEmpty()
                matchesCriteria(actual, criteria)
            }
            if (function == "COUNTIF") return matched.size.toString()
            val numbers = matched.mapNotNull { index ->
                val coordinate = sumCells[index]
                evaluateCell(rows, coordinate.first, coordinate.second, visiting)?.toDoubleOrNull()
            }
            if (function == "AVERAGEIF" && numbers.isEmpty()) return "#DIV/0!"
            return format(if (function == "SUMIF") numbers.sum() else numbers.average())
        }
        if (function in setOf("CORREL", "PEARSON", "SLOPE", "INTERCEPT", "RSQ", "DEVSQ")) {
            val expectedArgs = if (function == "DEVSQ") 1 else 2
            if (args.size != expectedArgs) return "#VALUE!"
            fun coordinates(argument: String): List<Pair<Int, Int>>? = parseRange(argument)
            if (function == "DEVSQ") {
                val cells = coordinates(args[0]) ?: return "#VALUE!"
                val numbers = cells.mapNotNull { (r, c) ->
                    evaluateCell(rows, r, c, visiting)?.toDoubleOrNull()
                }
                if (numbers.isEmpty()) return "#NUM!"
                val mean = numbers.average()
                return format(numbers.sumOf { (it - mean) * (it - mean) })
            }
            val yCells = coordinates(args[0]) ?: return "#VALUE!"
            val xCells = coordinates(args[1]) ?: return "#VALUE!"
            if (xCells.size != yCells.size) return "#N/A"
            val pairs = xCells.zip(yCells).mapNotNull { (xCell, yCell) ->
                val xValue = evaluateCell(rows, xCell.first, xCell.second, visiting)?.toDoubleOrNull()
                val yValue = evaluateCell(rows, yCell.first, yCell.second, visiting)?.toDoubleOrNull()
                if (xValue == null || yValue == null) null else xValue to yValue
            }
            if (pairs.size < 2) return "#N/A"
            val x = pairs.map { it.first }
            val y = pairs.map { it.second }
            val meanX = x.average()
            val meanY = y.average()
            val sumXX = x.sumOf { (it - meanX) * (it - meanX) }
            val sumYY = y.sumOf { (it - meanY) * (it - meanY) }
            val sumXY = pairs.sumOf { (it.first - meanX) * (it.second - meanY) }
            if (sumXX == 0.0) return "#DIV/0!"
            val slope = sumXY / sumXX
            return when (function) {
                "CORREL", "PEARSON" -> if (sumYY == 0.0) "#DIV/0!" else format(sumXY / kotlin.math.sqrt(sumXX * sumYY))
                "SLOPE" -> format(slope)
                "INTERCEPT" -> format(meanY - slope * meanX)
                else -> if (sumYY == 0.0) "#DIV/0!" else format((sumXY * sumXY) / (sumXX * sumYY))
            }
        }
        if (function in setOf("LARGE", "SMALL", "RANK.EQ", "RANK.AVG", "PERCENTILE.INC", "QUARTILE.INC", "COUNTBLANK", "GEOMEAN", "HARMEAN", "AVEDEV")) {
            fun numericValues(argument: String): List<Double> {
                val range = parseRange(argument)
                return if (range != null) range.mapNotNull { (r, c) ->
                    evaluateCell(rows, r, c, visiting)?.toDoubleOrNull()
                } else listOfNotNull(resolveArgument(argument, rows, visiting)?.toDoubleOrNull())
            }
            if (function == "COUNTBLANK") {
                if (args.size != 1) return "#VALUE!"
                val cells = parseRange(args[0]) ?: return "#VALUE!"
                return cells.count { (r, c) -> evaluateCell(rows, r, c, visiting).isNullOrEmpty() }.toString()
            }
            if (function == "LARGE" || function == "SMALL") {
                if (args.size != 2) return "#VALUE!"
                val numbers = numericValues(args[0]).sorted()
                val k = resolveArgument(args[1], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                if (k < 1 || k > numbers.size) return "#NUM!"
                return format(if (function == "LARGE") numbers[numbers.size - k] else numbers[k - 1])
            }
            if (function == "RANK.EQ" || function == "RANK.AVG") {
                if (args.size !in 2..3) return "#VALUE!"
                val number = resolveArgument(args[0], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                val numbers = numericValues(args[1])
                if (numbers.isEmpty()) return "#N/A"
                val descending = args.getOrNull(2)?.let { resolveArgument(it, rows, visiting)?.toIntOrNull() != 1 } ?: true
                val ahead = numbers.count { if (descending) it > number else it < number }
                val tied = numbers.count { it == number }
                if (tied == 0) return "#N/A"
                return format(ahead + 1.0 + if (function == "RANK.AVG") (tied - 1) / 2.0 else 0.0)
            }
            if (function == "PERCENTILE.INC" || function == "QUARTILE.INC") {
                if (args.size != 2) return "#VALUE!"
                val numbers = numericValues(args[0]).sorted()
                if (numbers.isEmpty()) return "#NUM!"
                val parameter = resolveArgument(args[1], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                val percentile = if (function == "QUARTILE.INC") {
                    if (parameter !in 0.0..4.0) return "#NUM!"
                    parameter / 4.0
                } else {
                    if (parameter !in 0.0..1.0) return "#NUM!"
                    parameter
                }
                val position = percentile * (numbers.size - 1)
                val lower = position.toInt()
                val upper = kotlin.math.ceil(position).toInt()
                val fraction = position - lower
                return format(numbers[lower] + (numbers[upper] - numbers[lower]) * fraction)
            }
            val numbers = args.flatMap(::numericValues)
            if (numbers.isEmpty()) return "#NUM!"
            return when (function) {
                "GEOMEAN" -> if (numbers.any { it <= 0.0 }) "#NUM!" else format(kotlin.math.exp(numbers.map { kotlin.math.ln(it) }.average()))
                "HARMEAN" -> if (numbers.any { it <= 0.0 }) "#NUM!" else format(numbers.size / numbers.sumOf { 1.0 / it })
                "AVEDEV" -> {
                    val average = numbers.average()
                    format(numbers.map { kotlin.math.abs(it - average) }.average())
                }
                else -> "#VALUE!"
            }
        }
        if (function in setOf("FORECAST", "FORECAST.LINEAR", "TREND", "NORM.DIST", "NORM.S.DIST", "BINOM.DIST", "POISSON.DIST")) {
            fun numbers(argument: String): List<Double> {
                val cells = parseRange(argument)
                return if (cells != null) cells.mapNotNull { (r, col) -> evaluateCell(rows, r, col, visiting)?.toDoubleOrNull() }
                else listOfNotNull(resolveArgument(argument, rows, visiting)?.toDoubleOrNull())
            }
            fun boolArg(index: Int): Boolean? = args.getOrNull(index)?.let {
                when (resolveArgument(it, rows, visiting)?.uppercase()) {
                    "TRUE" -> true
                    "FALSE" -> false
                    else -> null
                }
            }
            fun erf(x: Double): Double {
                val sign = if (x < 0.0) -1.0 else 1.0
                val z = kotlin.math.abs(x) / kotlin.math.sqrt(2.0)
                val t = 1.0 / (1.0 + 0.3275911 * z)
                val y = 1.0 - (((((1.061405429 * t - 1.453152027) * t) + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t * kotlin.math.exp(-z * z)
                return sign * y
            }
            fun combination(n: Int, k: Int): Double {
                if (k !in 0..n) return 0.0
                val count = minOf(k, n - k)
                return (1..count).fold(1.0) { acc, i -> acc * (n - count + i).toDouble() / i }
            }
            when (function) {
                "FORECAST", "FORECAST.LINEAR", "TREND" -> {
                    if (args.size !in 3..5) return "#VALUE!"
                    val target = resolveArgument(args[0], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                    val knownY = numbers(args[1])
                    val knownX = numbers(args[2])
                    if (knownY.isEmpty() || knownY.size != knownX.size) return "#N/A"
                    val meanX = knownX.average()
                    val meanY = knownY.average()
                    val variance = knownX.sumOf { (it - meanX) * (it - meanX) }
                    if (variance == 0.0) return "#DIV/0!"
                    val slope = knownX.zip(knownY).sumOf { (x, y) -> (x - meanX) * (y - meanY) } / variance
                    return format(meanY + slope * (target - meanX))
                }
                "NORM.S.DIST", "NORM.DIST" -> {
                    val standard = function == "NORM.S.DIST"
                    if ((!standard && args.size != 4) || (standard && args.size != 2)) return "#VALUE!"
                    val x = resolveArgument(args[0], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                    val mean = if (standard) 0.0 else resolveArgument(args[1], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                    val sd = if (standard) 1.0 else resolveArgument(args[2], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                    val cumulative = boolArg(if (standard) 1 else 3) ?: return "#VALUE!"
                    if (sd <= 0.0) return "#NUM!"
                    val z = (x - mean) / sd
                    return format(if (cumulative) 0.5 * (1.0 + erf(z)) else kotlin.math.exp(-0.5 * z * z) / (sd * kotlin.math.sqrt(2.0 * Math.PI)))
                }
                "BINOM.DIST" -> {
                    if (args.size != 4) return "#VALUE!"
                    val successes = resolveArgument(args[0], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    val trials = resolveArgument(args[1], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    val probability = resolveArgument(args[2], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                    val cumulative = boolArg(3) ?: return "#VALUE!"
                    if (trials < 0 || successes < 0 || successes > trials || probability !in 0.0..1.0) return "#NUM!"
                    fun mass(k: Int): Double = combination(trials, k) * Math.pow(probability, k.toDouble()) * Math.pow(1.0 - probability, (trials - k).toDouble())
                    return format(if (cumulative) (0..successes).sumOf(::mass) else mass(successes))
                }
                "POISSON.DIST" -> {
                    if (args.size != 3) return "#VALUE!"
                    val x = resolveArgument(args[0], rows, visiting)?.toIntOrNull() ?: return "#VALUE!"
                    val mean = resolveArgument(args[1], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                    val cumulative = boolArg(2) ?: return "#VALUE!"
                    if (x < 0 || mean < 0.0) return "#NUM!"
                    fun mass(k: Int): Double {
                        var factorial = 1.0
                        for (n in 2..k) factorial *= n
                        return Math.exp(-mean) * Math.pow(mean, k.toDouble()) / factorial
                    }
                    return format(if (cumulative) (0..x).sumOf(::mass) else mass(x))
                }
            }
        }
        if (function in setOf("SLN", "SYD", "DB", "DDB")) {
            fun value(index: Int, default: Double? = null): Double? =
                args.getOrNull(index)?.let { resolveArgument(it, rows, visiting)?.toDoubleOrNull() } ?: default
            if (args.size !in 3..5) return "#VALUE!"
            val cost = value(0) ?: return "#VALUE!"
            val salvage = value(1) ?: return "#VALUE!"
            val life = value(2) ?: return "#VALUE!"
            val period = value(3, 1.0) ?: return "#VALUE!"
            val factor = value(4, if (function == "DB") 12.0 else 2.0) ?: return "#VALUE!"
            if (cost <= 0.0 || salvage < 0.0 || salvage > cost || life <= 0.0 || period < 1.0 || factor <= 0.0) return "#NUM!"
            if (function == "SLN") return format((cost - salvage) / life)
            if (period > kotlin.math.ceil(life)) return "0"
            if (function == "SYD") return format((cost - salvage) * (life - period + 1.0) * 2.0 / (life * (life + 1.0)))
            if (function == "DDB") {
                var book = cost
                var depreciation = 0.0
                repeat(period.toInt()) { index ->
                    val amount = minOf(book, book * factor / life, maxOf(0.0, book - salvage))
                    depreciation = amount
                    book -= amount
                }
                return format(depreciation)
            }
            val months = value(4, 12.0) ?: return "#VALUE!"
            if (months !in 1.0..12.0) return "#NUM!"
            val rate = 1.0 - Math.pow(salvage / cost, 1.0 / life)
            var book = cost
            var depreciation = 0.0
            repeat(period.toInt()) { index ->
                depreciation = if (index == 0) cost * rate * months / 12.0
                    else if (index.toDouble() < life) book * rate
                    else book * rate * (12.0 - months) / 12.0
                depreciation = minOf(depreciation, maxOf(0.0, book - salvage))
                book -= depreciation
            }
            return format(depreciation)
        }
        if (function == "XNPV" || function == "XIRR") {
            if (args.size !in 2..3) return "#VALUE!"
            fun dateValue(argument: String): java.time.LocalDate? {
                val raw = resolveArgument(argument, rows, visiting) ?: argument.trim().trim('"')
                val serial = raw.toDoubleOrNull()
                return try {
                    if (serial != null) java.time.LocalDate.of(1899, 12, 30).plusDays(serial.toLong())
                    else java.time.LocalDate.parse(raw)
                } catch (_: Exception) { null }
            }
            fun values(argument: String): List<Double> {
                val cells = parseRange(argument) ?: return listOfNotNull(resolveArgument(argument, rows, visiting)?.toDoubleOrNull())
                return cells.mapNotNull { (r, col) -> evaluateCell(rows, r, col, visiting)?.toDoubleOrNull() }
            }
            fun dates(argument: String): List<java.time.LocalDate> {
                val cells = parseRange(argument) ?: return listOfNotNull(dateValue(argument))
                return cells.mapNotNull { (r, col) -> evaluateCell(rows, r, col, visiting)?.let { dateValue(it) } }
            }
            val cashArg = if (function == "XNPV") args.getOrNull(1) ?: return "#VALUE!" else args[0]
            val dateArg = if (function == "XNPV") args.getOrNull(2) ?: return "#VALUE!" else args[1]
            val cash = values(cashArg)
            val dateList = dates(dateArg)
            if (cash.size < 2 || cash.size != dateList.size || dateList.zipWithNext().any { it.first.isAfter(it.second) }) return "#NUM!"
            val base = dateList.first()
            if (function == "XNPV") {
                val rate = resolveArgument(args[0], rows, visiting)?.toDoubleOrNull() ?: return "#VALUE!"
                if (rate <= -1.0) return "#NUM!"
                return format(cash.zip(dateList).sumOf { (amount, date) ->
                    amount / Math.pow(1.0 + rate, java.time.temporal.ChronoUnit.DAYS.between(base, date) / 365.0)
                })
            }
            if (args.size == 3 && resolveArgument(args[2], rows, visiting)?.toDoubleOrNull() == null) return "#VALUE!"
            val guess = args.getOrNull(2)?.let { resolveArgument(it, rows, visiting)?.toDoubleOrNull() } ?: 0.1
            if (cash.none { it < 0.0 } || cash.none { it > 0.0 }) return "#NUM!"
            var rate = guess.coerceAtLeast(-0.99)
            repeat(100) {
                val f = cash.zip(dateList).sumOf { (amount, date) ->
                    amount / Math.pow(1.0 + rate, java.time.temporal.ChronoUnit.DAYS.between(base, date) / 365.0)
                }
                if (kotlin.math.abs(f) < 1e-9) return format(rate)
                val h = 1e-6
                val nextF = cash.zip(dateList).sumOf { (amount, date) ->
                    amount / Math.pow(1.0 + rate + h, java.time.temporal.ChronoUnit.DAYS.between(base, date) / 365.0)
                }
                val derivative = (nextF - f) / h
                if (!derivative.isFinite() || kotlin.math.abs(derivative) < 1e-12) return "#NUM!"
                val next = rate - f / derivative
                if (!next.isFinite() || next <= -1.0 || next > 1e6) return "#NUM!"
                rate = next
            }
            return "#NUM!"
        }
        if (function in setOf("RATE", "IRR", "MIRR")) {
            fun rangeNumbers(argument: String): List<Double> {
                val cells = parseRange(argument) ?: return listOfNotNull(resolveArgument(argument, rows, visiting)?.toDoubleOrNull())
                return cells.mapNotNull { (r, col) -> evaluateCell(rows, r, col, visiting)?.toDoubleOrNull() }
            }
            fun argNumber(index: Int, default: Double? = null): Double? =
                args.getOrNull(index)?.let { resolveArgument(it, rows, visiting)?.toDoubleOrNull() } ?: default
            fun solveRoot(functionValue: (Double) -> Double, initial: Double): Double? {
                var x = initial.coerceIn(-0.9, 5.0)
                repeat(100) {
                    val y = functionValue(x)
                    if (!y.isFinite()) return null
                    if (kotlin.math.abs(y) < 1e-10) return x
                    val h = 1e-6 * (kotlin.math.abs(x) + 1.0)
                    val derivative = (functionValue(x + h) - functionValue(x - h)) / (2.0 * h)
                    if (!derivative.isFinite() || kotlin.math.abs(derivative) < 1e-14) return null
                    val next = x - y / derivative
                    if (!next.isFinite() || next <= -1.0 || next > 1e6) return null
                    if (kotlin.math.abs(next - x) < 1e-12) return next
                    x = next
                }
                return null
            }
            if (function == "RATE") {
                if (args.size !in 3..6) return "#VALUE!"
                val n = argNumber(0) ?: return "#VALUE!"
                val pmt = argNumber(1) ?: return "#VALUE!"
                val pv = argNumber(2) ?: return "#VALUE!"
                val fv = argNumber(3, 0.0) ?: return "#VALUE!"
                val type = argNumber(4, 0.0) ?: return "#VALUE!"
                val guess = argNumber(5, 0.1) ?: return "#VALUE!"
                if (n <= 0.0 || type !in 0.0..1.0) return "#NUM!"
                val root = solveRoot({ rate ->
                    if (kotlin.math.abs(rate) < 1e-10) pv + pmt * n + fv
                    else pv * Math.pow(1.0 + rate, n) +
                        pmt * (1.0 + rate * type) * (Math.pow(1.0 + rate, n) - 1.0) / rate + fv
                }, guess) ?: return "#NUM!"
                return format(root)
            }
            if (function == "IRR") {
                if (args.size !in 1..2) return "#VALUE!"
                val flows = rangeNumbers(args[0])
                if (flows.size < 2 || flows.none { it < 0.0 } || flows.none { it > 0.0 }) return "#NUM!"
                val guess = argNumber(1, 0.1) ?: return "#VALUE!"
                val root = solveRoot({ rate ->
                    flows.mapIndexed { index, value -> value / Math.pow(1.0 + rate, index.toDouble()) }.sum()
                }, guess) ?: return "#NUM!"
                return format(root)
            }
            if (args.size != 3) return "#VALUE!"
            val flows = rangeNumbers(args[0])
            val financeRate = argNumber(1) ?: return "#VALUE!"
            val reinvestRate = argNumber(2) ?: return "#VALUE!"
            if (flows.size < 2 || financeRate <= -1.0 || reinvestRate <= -1.0 ||
                flows.none { it < 0.0 } || flows.none { it > 0.0 }) return "#NUM!"
            val last = flows.lastIndex
            val negativePv = flows.mapIndexed { index, value ->
                if (value < 0.0) value / Math.pow(1.0 + financeRate, index.toDouble()) else 0.0
            }.sum()
            val positiveFv = flows.mapIndexed { index, value ->
                if (value > 0.0) value * Math.pow(1.0 + reinvestRate, (last - index).toDouble()) else 0.0
            }.sum()
            if (negativePv == 0.0) return "#DIV/0!"
            return format(Math.pow(positiveFv / -negativePv, 1.0 / last) - 1.0)
        }
        if (function in setOf("PMT", "PV", "FV", "NPER", "NPV")) {
            fun numberAt(index: Int, default: Double? = null): Double? =
                args.getOrNull(index)?.let { resolveArgument(it, rows, visiting)?.toDoubleOrNull() } ?: default
            if (function == "NPV") {
                if (args.size < 2) return "#VALUE!"
                val rate = numberAt(0) ?: return "#VALUE!"
                if (rate <= -1.0) return "#NUM!"
                val flows = args.drop(1).flatMap { arg ->
                    val cells = parseRange(arg)
                    if (cells != null) cells.mapNotNull { (r, col) ->
                        evaluateCell(rows, r, col, visiting)?.toDoubleOrNull()
                    } else listOfNotNull(resolveArgument(arg, rows, visiting)?.toDoubleOrNull())
                }
                return format(flows.mapIndexed { i, value -> value / Math.pow(1.0 + rate, (i + 1).toDouble()) }.sum())
            }
            if (args.size !in 3..5) return "#VALUE!"
            val rate = numberAt(0) ?: return "#VALUE!"
            if (rate <= -1.0) return "#NUM!"
            if (function == "NPER") {
                val pmt = numberAt(1) ?: return "#VALUE!"
                val pv = numberAt(2) ?: return "#VALUE!"
                val fv = numberAt(3, 0.0) ?: return "#VALUE!"
                val type = numberAt(4, 0.0) ?: return "#VALUE!"
                if (type !in 0.0..1.0) return "#NUM!"
                if (rate == 0.0) {
                    if (pmt == 0.0) return "#NUM!"
                    return format(-(pv + fv) / pmt)
                }
                val numerator = pmt * (1.0 + rate * type) - fv * rate
                val denominator = pv * rate + pmt * (1.0 + rate * type)
                return if (denominator == 0.0 || numerator / denominator <= 0.0) "#NUM!"
                    else format(kotlin.math.ln(numerator / denominator) / kotlin.math.ln(1.0 + rate))
            }
            val periods = numberAt(1) ?: return "#VALUE!"
            if (periods <= 0.0) return "#NUM!"
            val type = numberAt(4, 0.0) ?: return "#VALUE!"
            if (type !in 0.0..1.0) return "#NUM!"
            val growth = Math.pow(1.0 + rate, periods)
            val annuity = if (rate == 0.0) periods else (growth - 1.0) / rate
            return when (function) {
                "PMT" -> {
                    val pv = numberAt(2) ?: return "#VALUE!"
                    val fv = numberAt(3, 0.0) ?: return "#VALUE!"
                    format(if (rate == 0.0) -(pv + fv) / periods
                        else -(pv * growth + fv) * rate / ((1.0 + rate * type) * (growth - 1.0)))
                }
                "PV" -> {
                    val pmt = numberAt(2) ?: return "#VALUE!"
                    val fv = numberAt(3, 0.0) ?: return "#VALUE!"
                    format(if (rate == 0.0) -(fv + pmt * periods)
                        else -(fv + pmt * (1.0 + rate * type) * annuity) / growth)
                }
                "FV" -> {
                    val pmt = numberAt(2) ?: return "#VALUE!"
                    val pv = numberAt(3, 0.0) ?: return "#VALUE!"
                    format(-(pv * growth + pmt * (1.0 + rate * type) * annuity))
                }
                else -> "#VALUE!"
            }
        }
        if (function !in setOf(
            "SUM", "AVERAGE", "MIN", "MAX", "COUNT", "COUNTA", "PRODUCT", "MOD", "ABS",
            "ROUND", "ROUNDUP", "ROUNDDOWN", "INT", "TRUNC", "SQRT", "POWER",
            "MEDIAN", "MODE", "MODE.SNGL", "STDEV", "STDEV.S", "STDEV.P", "VAR", "VAR.S", "VAR.P",
            "CEILING", "FLOOR", "CEILING.MATH", "FLOOR.MATH", "LOG", "LN", "LOG10", "EXP", "PI", "SIGN", "EVEN", "ODD", "FACT", "GCD", "LCM", "COMBIN", "PERMUT", "RADIANS", "DEGREES", "SIN", "COS", "TAN", "ASIN", "ACOS", "ATAN", "ATAN2"
        )) return null
        val values = mutableListOf<Double>()
        for (arg in args) {
            val range = Regex("""^(\\$?[A-Z]+\\$?[0-9]+):(\\$?[A-Z]+\\$?[0-9]+)$""", RegexOption.IGNORE_CASE).matchEntire(arg.trim())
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
            "COUNTA" -> args.sumOf { arg ->
                val range = parseRange(arg)
                if (range != null) range.count { coordinate ->
                    !evaluateCell(rows, coordinate.first, coordinate.second, visiting).isNullOrBlank()
                }.toDouble() else if (resolveArgument(arg, rows, visiting).isNullOrBlank()) 0.0 else 1.0
            }
            "PRODUCT" -> values.fold(1.0) { acc, value -> acc * value }
            "MOD" -> {
                if (values.size != 2 || values[1] == 0.0) return "#DIV/0!"
                values[0] % values[1]
            }
            "ABS" -> kotlin.math.abs(values.singleOrNull() ?: return null)
            "ROUND", "ROUNDUP", "ROUNDDOWN" -> {
                if (values.isEmpty() || values.size > 2) return null
                val places = values.getOrElse(1) { 0.0 }.toInt().coerceIn(-12, 12)
                val factor = Math.pow(10.0, places.toDouble())
                val scaled = values[0] * factor
                val rounded = when (function) {
                    "ROUNDUP" -> if (scaled >= 0) kotlin.math.ceil(scaled) else kotlin.math.floor(scaled)
                    "ROUNDDOWN" -> if (scaled >= 0) kotlin.math.floor(scaled) else kotlin.math.ceil(scaled)
                    else -> kotlin.math.round(scaled)
                }
                rounded / factor
            }
            "INT" -> kotlin.math.floor(values.singleOrNull() ?: return null)
            "TRUNC" -> {
                if (values.isEmpty() || values.size > 2) return null
                val places = values.getOrElse(1) { 0.0 }.toInt().coerceIn(-12, 12)
                val factor = Math.pow(10.0, places.toDouble())
                (if (values[0] >= 0) kotlin.math.floor(values[0] * factor) else kotlin.math.ceil(values[0] * factor)) / factor
            }
            "SQRT" -> {
                val value = values.singleOrNull() ?: return null
                if (value < 0) return "#NUM!"
                kotlin.math.sqrt(value)
            }
            "POWER" -> {
                if (values.size != 2) return null
                Math.pow(values[0], values[1])
            }
            "MEDIAN" -> {
                if (values.isEmpty()) return "#NUM!"
                val sorted = values.sorted()
                val middle = sorted.size / 2
                if (sorted.size % 2 == 1) sorted[middle]
                else (sorted[middle - 1] + sorted[middle]) / 2.0
            }
            "MODE", "MODE.SNGL" -> {
                values.groupingBy { it }.eachCount().entries
                    .filter { it.value > 1 }
                    .maxByOrNull { it.value }?.key ?: return "#N/A"
            }
            "STDEV", "STDEV.S", "VAR", "VAR.S", "STDEV.P", "VAR.P" -> {
                val sample = function in setOf("STDEV", "STDEV.S", "VAR", "VAR.S")
                if (values.isEmpty() || (sample && values.size < 2)) return "#DIV/0!"
                val mean = values.average()
                val sumSquares = values.sumOf { (it - mean) * (it - mean) }
                val variance = sumSquares / if (sample) (values.size - 1) else values.size
                if (function.startsWith("STDEV")) kotlin.math.sqrt(variance) else variance
            }
            "CEILING", "FLOOR" -> {
                if (values.size !in 1..2) return null
                val significance = values.getOrElse(1) { 1.0 }
                if (significance <= 0.0) return "#NUM!"
                val quotient = values[0] / significance
                (if (function == "CEILING") kotlin.math.ceil(quotient) else kotlin.math.floor(quotient)) * significance
            }
            "LOG" -> {
                if (values.size !in 1..2) return null
                val base = values.getOrElse(1) { 10.0 }
                if (values[0] <= 0.0 || base <= 0.0 || base == 1.0) return "#NUM!"
                kotlin.math.ln(values[0]) / kotlin.math.ln(base)
            }
            "LN", "LOG10" -> {
                val value = values.singleOrNull() ?: return null
                if (value <= 0.0) return "#NUM!"
                if (function == "LN") kotlin.math.ln(value) else kotlin.math.log10(value)
            }
            "EXP" -> kotlin.math.exp(values.singleOrNull() ?: return null)
            "PI" -> if (values.isEmpty()) Math.PI else return null
            "SIGN" -> {
                val value = values.singleOrNull() ?: return null
                when { value < 0.0 -> -1.0; value > 0.0 -> 1.0; else -> 0.0 }
            }
            "CEILING.MATH", "FLOOR.MATH" -> {
                if (values.size !in 1..3) return null
                val number = values[0]
                val significance = kotlin.math.abs(values.getOrElse(1) { 1.0 })
                if (significance == 0.0) 0.0 else {
                    val quotient = kotlin.math.abs(number) / significance
                    val roundUp = function == "CEILING.MATH"
                    val rounded = when {
                        number < 0.0 && roundUp -> kotlin.math.floor(quotient)
                        number < 0.0 && !roundUp -> kotlin.math.ceil(quotient)
                        roundUp -> kotlin.math.ceil(quotient)
                        else -> kotlin.math.floor(quotient)
                    }
                    rounded * significance * if (number < 0.0) -1.0 else 1.0
                }
            }
            "EVEN", "ODD" -> {
                val number = values.singleOrNull() ?: return null
                val magnitude = kotlin.math.abs(number)
                val rounded = if (function == "EVEN") kotlin.math.ceil(magnitude / 2.0) * 2.0
                    else kotlin.math.ceil((magnitude - 1.0).coerceAtLeast(0.0) / 2.0) * 2.0 + 1.0
                rounded * if (number < 0.0) -1.0 else 1.0
            }
            "FACT" -> {
                val n = values.singleOrNull()?.toInt() ?: return null
                if (n < 0 || n > 170) return "#NUM!"
                (2..n).fold(1.0) { acc, v -> acc * v }
            }
            "GCD", "LCM" -> {
                if (values.isEmpty()) return "#VALUE!"
                val numbers = values.map {
                    if (!it.isFinite() || it < 0.0 || it > Int.MAX_VALUE) return "#NUM!"
                    it.toInt()
                }
                fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)
                if (function == "GCD") numbers.reduce(::gcd).toDouble()
                else numbers.fold(1.0) { acc, n ->
                    if (n == 0) 0.0 else {
                        val g = gcd(acc.toLong().coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), n)
                        acc / g * n
                    }
                }
            }
            "COMBIN", "PERMUT" -> {
                if (values.size != 2) return null
                val n = values[0].toInt()
                val k = values[1].toInt()
                if (n < 0 || k < 0 || k > n || n > 170) return "#NUM!"
                val count = if (function == "COMBIN") minOf(k, n - k) else k
                (0 until count).fold(1.0) { acc, index ->
                    acc * (n - index).toDouble() / if (function == "COMBIN") (index + 1).toDouble() else 1.0
                }
            }
            "RADIANS", "DEGREES" -> {
                val value = values.singleOrNull() ?: return null
                if (function == "RADIANS") Math.toRadians(value) else Math.toDegrees(value)
            }
            "SIN", "COS", "TAN", "ASIN", "ACOS", "ATAN" -> {
                val value = values.singleOrNull() ?: return null
                when (function) {
                    "SIN" -> kotlin.math.sin(value)
                    "COS" -> kotlin.math.cos(value)
                    "TAN" -> kotlin.math.tan(value)
                    "ASIN" -> if (value !in -1.0..1.0) return "#NUM!" else kotlin.math.asin(value)
                    "ACOS" -> if (value !in -1.0..1.0) return "#NUM!" else kotlin.math.acos(value)
                    else -> kotlin.math.atan(value)
                }
            }
            "ATAN2" -> {
                if (values.size != 2) return null
                if (values[0] == 0.0 && values[1] == 0.0) return "#DIV/0!"
                kotlin.math.atan2(values[1], values[0])
            }
            else -> return null
        }
        return format(result)
    }

    private fun parseRange(source: String): List<Pair<Int, Int>>? {
        val match = Regex("""^(\$?[A-Z]+\$?[0-9]+):(\$?[A-Z]+\$?[0-9]+)$""", RegexOption.IGNORE_CASE).matchEntire(source.trim())
            ?: return null
        val start = parseReference(match.groupValues[1]) ?: return null
        val end = parseReference(match.groupValues[2]) ?: return null
        val minRow = minOf(start.first, end.first)
        val maxRow = maxOf(start.first, end.first)
        val minColumn = minOf(start.second, end.second)
        val maxColumn = maxOf(start.second, end.second)
        return buildList {
            for (row in minRow..maxRow) for (column in minColumn..maxColumn) add(row to column)
        }
    }



    private fun compareLookup(actual: String, expected: String): Int {
        val a = actual.toDoubleOrNull(); val b = expected.toDoubleOrNull()
        return if (a != null && b != null) a.compareTo(b) else actual.compareTo(expected, ignoreCase = true)
    }

    private fun lookupEquals(actual: String, expected: String): Boolean {
        val a = actual.toDoubleOrNull()
        val b = expected.toDoubleOrNull()
        return if (a != null && b != null) a == b else actual.equals(expected, ignoreCase = true)
    }

    private fun matchesCriteria(actual: String, criteria: String): Boolean {
        val operators = listOf(">=", "<=", "<>", ">", "<", "=")
        val operator = operators.firstOrNull { criteria.startsWith(it) } ?: "="
        val expected = if (operator == "=" && criteria.startsWith("=")) criteria.drop(1) else criteria.removePrefix(operator)
        val leftNumber = actual.toDoubleOrNull()
        val rightNumber = expected.toDoubleOrNull()
        if (leftNumber == null && rightNumber == null && (expected.contains("*") || expected.contains("?"))) {
            val pattern = expected.map { char ->
                when (char) { '*' -> ".*"; '?' -> "."; else -> Regex.escape(char.toString()) }
            }.joinToString("")
            val matched = Regex("^$pattern$", RegexOption.IGNORE_CASE).matches(actual)
            return if (operator == "<>") !matched else matched
        }
        val comparison = if (leftNumber != null && rightNumber != null) leftNumber.compareTo(rightNumber)
            else actual.compareTo(expected, ignoreCase = true)
        return when (operator) {
            ">=" -> comparison >= 0
            "<=" -> comparison <= 0
            "<>" -> comparison != 0
            ">" -> comparison > 0
            "<" -> comparison < 0
            else -> comparison == 0
        }
    }

    private fun truthValue(value: String): Boolean? = when (value.trim().uppercase()) {
        "TRUE" -> true
        "FALSE", "" -> false
        else -> value.toDoubleOrNull()?.let { it != 0.0 }
    }

    private fun evaluateCondition(source: String, rows: List<List<String>>, visiting: MutableSet<String>): Boolean? {
        val operators = listOf(">=", "<=", "<>", "=", ">", "<")
        val operator = operators.firstOrNull { source.contains(it) } ?: return null
        val parts = source.split(operator, limit = 2)
        if (parts.size != 2) return null
        val left = resolveArgument(parts[0], rows, visiting) ?: return null
        val right = resolveArgument(parts[1], rows, visiting) ?: return null
        val leftNumber = left.toDoubleOrNull()
        val rightNumber = right.toDoubleOrNull()
        val comparison = if (leftNumber != null && rightNumber != null) {
            leftNumber.compareTo(rightNumber)
        } else {
            left.compareTo(right, ignoreCase = true)
        }
        return when (operator) {
            ">=" -> comparison >= 0
            "<=" -> comparison <= 0
            "<>" -> comparison != 0
            "=" -> comparison == 0
            ">" -> comparison > 0
            "<" -> comparison < 0
            else -> null
        }
    }

    private fun resolveArgument(source: String, rows: List<List<String>>, visiting: MutableSet<String>): String? {
        val value = source.trim()
        if (value.length >= 2 && value.first() == '"' && value.last() == '"') {
            return value.substring(1, value.length - 1).replace("\"\"", "\"")
        }
        val reference = parseReference(value)
        if (reference != null) return evaluateCell(rows, reference.first, reference.second, visiting)
        if (value.startsWith("=")) return evaluateFormula(value.drop(1), rows, visiting)
        if (Regex("""^[A-Za-z]+\((.*)\)""").matches(value)) return evaluateFormula(value, rows, visiting)
        if (value.any { it in "+-*/×÷()" }) return evaluateArithmetic(value, rows, visiting)
        return value
    }

    private fun evaluateArithmetic(
        source: String,
        rows: List<List<String>>,
        visiting: MutableSet<String>
    ): String? {
        return try {
            val parser = ArithmeticParser(source) { reference ->
                val cell = parseReference(reference) ?: throw IllegalArgumentException("Referensi sel tidak valid")
                val value = evaluateCell(rows, cell.first, cell.second, visiting)
                if (value == "#CYCLE") throw IllegalStateException("#CYCLE")
                value?.toDoubleOrNull() ?: 0.0
            }
            format(parser.parse())
        } catch (error: IllegalStateException) {
            if (error.message == "#CYCLE") "#CYCLE" else null
        } catch (_: Exception) {
            null
        }
    }

    private class ArithmeticParser(
        private val source: String,
        private val resolveCell: (String) -> Double
    ) {
        private var position = 0

        fun parse(): Double {
            val value = expression()
            skipSpaces()
            require(position == source.length) { "Ekspresi tidak valid" }
            return value
        }

        private fun expression(): Double {
            var value = term()
            while (true) {
                skipSpaces()
                value = when {
                    consume('+') -> value + term()
                    consume('-') -> value - term()
                    else -> return value
                }
            }
        }

        private fun term(): Double {
            var value = factor()
            while (true) {
                skipSpaces()
                value = when {
                    consume('*') || consume('×') -> value * factor()
                    consume('/') || consume('÷') -> {
                        val divisor = factor()
                        require(divisor != 0.0) { "Pembagian dengan nol" }
                        value / divisor
                    }
                    else -> return value
                }
            }
        }

        private fun factor(): Double {
            skipSpaces()
            if (consume('+')) return factor()
            if (consume('-')) return -factor()
            if (consume('(')) {
                val value = expression()
                skipSpaces()
                require(consume(')')) { "Kurung tidak lengkap" }
                return value
            }
            val start = position
            if (position < source.length && (source[position].isLetter() || source[position] == '$')) {
                if (position < source.length && source[position] == '$') position++
                while (position < source.length && source[position].isLetter()) position++
                if (position < source.length && source[position] == '$') position++
                while (position < source.length && source[position].isDigit()) position++
                val reference = source.substring(start, position)
                require(reference.any(Char::isDigit)) { "Referensi sel tidak valid" }
                return resolveCell(reference)
            }
            while (position < source.length &&
                (source[position].isDigit() || source[position] == '.' || source[position] == ',')) position++
            require(position > start) { "Nilai angka diharapkan" }
            return source.substring(start, position).replace(',', '.').toDouble()
        }

        private fun consume(char: Char): Boolean {
            if (position < source.length && source[position] == char) {
                position++
                return true
            }
            return false
        }

        private fun skipSpaces() {
            while (position < source.length && source[position].isWhitespace()) position++
        }
    }

    private fun splitArguments(source: String): List<String> {
        if (source.isBlank()) return emptyList()
        val result = mutableListOf<String>()
        var start = 0
        var depth = 0
        var inString = false
        var index = 0
        while (index < source.length) {
            val char = source[index]
            if (char == '"') {
                if (inString && index + 1 < source.length && source[index + 1] == '"') {
                    index += 2
                    continue
                }
                inString = !inString
            } else if (!inString) {
                when (char) {
                    '(' -> depth++
                    ')' -> depth--
                    ',', ';' -> if (depth == 0) {
                        result.add(source.substring(start, index))
                        start = index + 1
                    }
                }
            }
            index++
        }
        result.add(source.substring(start))
        return result
    }

    private fun parseReference(reference: String): Pair<Int, Int>? {
        val match = Regex("""^\$?([A-Z]+)\$?([0-9]+)$""", RegexOption.IGNORE_CASE).matchEntire(reference) ?: return null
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
