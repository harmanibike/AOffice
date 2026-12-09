package com.harmanibike.tataoffice

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class XlsxDocument(val rows: List<List<String>>, val formats: Map<String, String>, val columnWidths: Map<Int, Int> = emptyMap(), val rowHeights: Map<Int, Int> = emptyMap(), val mergedCells: List<String> = emptyList())
data class XlsxSheet(val name: String, val rows: List<List<String>>, val formats: Map<String, String> = emptyMap(), val hidden: Boolean = false, val protected: Boolean = false, val tabColor: Long = 0xFF217346, val columnWidths: Map<Int, Int> = emptyMap(), val rowHeights: Map<Int, Int> = emptyMap(), val mergedCells: List<String> = emptyList(), val chartMetadata: String = "")

object XlsxCodec {
    // Batas dekompresi melindungi RAM saat membuka arsip XLSX yang rusak atau sangat besar.
    private const val MAX_ZIP_ENTRY_BYTES = 128L * 1024L * 1024L
    private const val MAX_ZIP_TOTAL_BYTES = 256L * 1024L * 1024L

    private fun readZipEntry(zip: ZipInputStream, remainingTotal: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var entryBytes = 0L
        while (true) {
            val count = zip.read(buffer)
            if (count < 0) break
            entryBytes += count
            if (entryBytes > MAX_ZIP_ENTRY_BYTES || entryBytes > remainingTotal) {
                error("Workbook terlalu besar untuk dibuka dengan aman. Coba gunakan file yang lebih kecil atau pecah data ke beberapa workbook.")
            }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    fun read(bytes: ByteArray): List<List<String>> = readDocument(bytes).rows

    fun readDocument(bytes: ByteArray): XlsxDocument {
        val entries = mutableMapOf<String, String>()
        val required = setOf("xl/worksheets/sheet1.xml", "xl/sharedStrings.xml", "xl/styles.xml")
        var totalInflated = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory && entry.name in required) {
                    val content = readZipEntry(zip, MAX_ZIP_TOTAL_BYTES - totalInflated)
                    totalInflated += content.size
                    entries[entry.name] = content.toString(Charsets.UTF_8)
                }
                zip.closeEntry()
            }
        }
        val sheet = entries["xl/worksheets/sheet1.xml"] ?: error("Sheet pertama XLSX tidak ditemukan")
        return parseSheet(sheet, entries["xl/sharedStrings.xml"].orEmpty(), entries["xl/styles.xml"].orEmpty())
    }

    private fun parseSheet(sheet: String, sharedXml: String, stylesXml: String): XlsxDocument {
        val shared = sharedXml.takeIf { it.isNotEmpty() }?.let(::readSharedStrings).orEmpty()
        val styleMap = readStyles(stylesXml)
        val data = sortedMapOf<Int, MutableMap<Int, String>>()
        val formats = mutableMapOf<String, String>()
        val rowRegex = Regex("""<row\b[^>]*>(.*?)</row>""", setOf(RegexOption.DOT_MATCHES_ALL))
        val cellRegex = Regex("""<c\b([^>]*)>(.*?)</c>""", setOf(RegexOption.DOT_MATCHES_ALL))
        val rowNumberRegex = Regex("""r="([0-9]+)"""")
        val cellReferenceRegex = Regex("""r="([A-Z]+)([0-9]+)"""")
        val typeRegex = Regex("""t="([^"]+)"""")
        val valueRegex = Regex("<v>(.*?)</v>", setOf(RegexOption.DOT_MATCHES_ALL))
        val formulaRegex = Regex("<f[^>]*>(.*?)</f>", setOf(RegexOption.DOT_MATCHES_ALL))
        val inlineTextRegex = Regex("<t[^>]*>(.*?)</t>", setOf(RegexOption.DOT_MATCHES_ALL))
        val styleRegex = Regex("""s="([0-9]+)"""")
        for (rowMatch in rowRegex.findAll(sheet)) {
            val rowNum = rowNumberRegex.find(rowMatch.value)?.groupValues?.get(1)?.toIntOrNull() ?: (data.size + 1)
            val cells = data.getOrPut(rowNum) { sortedMapOf() }
            for (cell in cellRegex.findAll(rowMatch.groupValues[1])) {
                val attrs = cell.groupValues[1]
                val refMatch = cellReferenceRegex.find(attrs) ?: continue
                val address = refMatch.groupValues[1] + refMatch.groupValues[2]
                val col = columnIndex(refMatch.groupValues[1])
                val type = typeRegex.find(attrs)?.groupValues?.get(1)
                val body = cell.groupValues[2]
                val raw = if (type == "inlineStr") {
                    inlineTextRegex.findAll(body).joinToString("") { decode(it.groupValues[1]) }
                } else valueRegex.find(body)?.groupValues?.get(1)?.let(::decode).orEmpty()
                val formula = formulaRegex.find(body)?.groupValues?.get(1)?.let(::decode)
                cells[col] = if (formula != null) "=" + formula else if (type == "s") shared.getOrNull(raw.toIntOrNull() ?: -1).orEmpty() else raw
                val style = styleRegex.find(attrs)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                styleMap[style]?.let { formats[address] = it }
            }
        }
        val columnWidths = mutableMapOf<Int, Int>()
        val colRegex = Regex("<col\\b([^>]*)/?>")
        for (match in colRegex.findAll(sheet)) {
            val attrs = match.groupValues[1]
            val first = Regex("min=\"([0-9]+)\"").find(attrs)?.groupValues?.get(1)?.toIntOrNull() ?: continue
            val last = Regex("max=\"([0-9]+)\"").find(attrs)?.groupValues?.get(1)?.toIntOrNull() ?: first
            val width = Regex("width=\"([0-9.]+)\"").find(attrs)?.groupValues?.get(1)?.toDoubleOrNull() ?: continue
            for (column in first..last) columnWidths[column - 1] = (width * 7.0).toInt().coerceIn(48, 320)
        }
        val rowHeights = mutableMapOf<Int, Int>()
        val heightRegex = Regex("<row\\b([^>]*)/?>")
        for (match in heightRegex.findAll(sheet)) {
            val attrs = match.groupValues[1]
            val row = Regex("r=\"([0-9]+)\"").find(attrs)?.groupValues?.get(1)?.toIntOrNull()?.minus(1) ?: continue
            val points = Regex("ht=\"([0-9.]+)\"").find(attrs)?.groupValues?.get(1)?.toDoubleOrNull() ?: continue
            rowHeights[row] = (points / 0.75).toInt().coerceIn(24, 96)
        }
        if (data.isEmpty()) return XlsxDocument(listOf(listOf("")), formats, columnWidths, rowHeights)
        val maxRow = data.lastKey()
        val maxCol = data.values.maxOfOrNull { it.keys.maxOrNull() ?: 1 } ?: 1
        val rows = (1..maxRow).map { r -> (1..maxCol).map { c -> data[r]?.get(c).orEmpty() } }
        val mergedCells = Regex("""<mergeCell\b[^>]*ref="([A-Z]+[0-9]+:[A-Z]+[0-9]+)"[^>]*/?>""").findAll(sheet).map { it.groupValues[1] }.toList()
        return XlsxDocument(rows, formats, columnWidths, rowHeights, mergedCells)
    }

    fun write(rows: List<List<String>>, formats: Map<String, String> = emptyMap(), mergedCells: List<String> = emptyList()): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            add(zip, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/><Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>""")
            add(zip, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            add(zip, "xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            add(zip, "xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/><Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/></Relationships>""")
            add(zip, "xl/styles.xml", stylesXml())
            val sheetRows = rows.mapIndexed { ri, row ->
                val cells = row.mapIndexed { ci, value ->
                    val ref = columnName(ci + 1) + (ri + 1)
                    val style = when (formats[ref]) { "Angka" -> 1; "Rupiah" -> 2; "Persen" -> 3; else -> 0 }
                    val styleAttr = if (style == 0) "" else " s=\"" + style + "\""
                    if (value.trim().startsWith("=")) {
                        val formula = value.trim().drop(1)
                        val cached = FormulaEngine.evaluateCell(rows, ri, ci)?.toDoubleOrNull() ?: 0.0
                        "<c r=\"" + ref + "\"" + styleAttr + "><f>" + escape(formula) + "</f><v>" + cached + "</v></c>"
                    } else {
                        val numeric = value.trim().replace(",", ".").toDoubleOrNull()
                        if (style != 0 && numeric != null) "<c r=\"" + ref + "\"" + styleAttr + "><v>" + numeric + "</v></c>"
                        else "<c r=\"" + ref + "\" t=\"inlineStr\"" + styleAttr + "><is><t xml:space=\"preserve\">" + escape(value) + "</t></is></c>"
                    }
                }.joinToString("")
                "<row r=\"" + (ri + 1) + "\">" + cells + "</row>"
            }.joinToString("")
            val mergesXml = if (mergedCells.isEmpty()) "" else buildString {
                append("""<mergeCells count="${mergedCells.size}">""")
                mergedCells.forEach { append("""<mergeCell ref="${escape(it)}"/>""") }
                append("</mergeCells>")
            }
            add(zip, "xl/worksheets/sheet1.xml", """<?xml version="1.0" encoding="UTF-8"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$sheetRows</sheetData>$mergesXml</worksheet>""")
        }
        return output.toByteArray()
    }


    fun readWorkbook(bytes: ByteArray): List<XlsxSheet> {
        // Ignore media, drawings, thumbnails and other ZIP parts not needed to populate the grid.
        val entries = mutableMapOf<String, ByteArray>()
        var totalInflated = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                val name = entry.name
                val needed = name == "xl/workbook.xml" ||
                    name == "xl/_rels/workbook.xml.rels" ||
                    name == "xl/sharedStrings.xml" ||
                    name == "xl/styles.xml" ||
                    (name.startsWith("xl/worksheets/") && name.endsWith(".xml"))
                if (!entry.isDirectory && needed) {
                    val content = readZipEntry(zip, MAX_ZIP_TOTAL_BYTES - totalInflated)
                    totalInflated += content.size
                    entries[name] = content
                }
                zip.closeEntry()
            }
        }
        val workbook = entries["xl/workbook.xml"]?.toString(Charsets.UTF_8)
            ?: run {
                val fallback = readDocument(bytes)
                return listOf(XlsxSheet("Sheet1", fallback.rows, fallback.formats, mergedCells = fallback.mergedCells))
            }
        val rels = entries["xl/_rels/workbook.xml.rels"]?.toString(Charsets.UTF_8).orEmpty()
        val relMap = Regex("""<Relationship\b([^>]*)/?>""").findAll(rels).associate { match ->
            val attrs = match.groupValues[1]
            val id = Regex("""Id="([^"]+)"""").find(attrs)?.groupValues?.get(1).orEmpty()
            val target = Regex("""Target="([^"]+)"""").find(attrs)?.groupValues?.get(1).orEmpty()
            val packagePath = if (target.startsWith("/")) target.removePrefix("/") else "xl/$target"
            val normalized = mutableListOf<String>()
            packagePath.split('/').forEach { segment ->
                when (segment) {
                    "", "." -> Unit
                    ".." -> if (normalized.isNotEmpty()) normalized.removeAt(normalized.lastIndex)
                    else -> normalized.add(segment)
                }
            }
            id to normalized.joinToString("/")
        }
        val chartMetadataBySheet = Regex("""<definedName\b[^>]*name="AksaraChart_([0-9]+)"[^>]*>(.*?)</definedName>""", setOf(RegexOption.DOT_MATCHES_ALL))
            .findAll(workbook).mapNotNull { match ->
                val index = match.groupValues[1].toIntOrNull()?.minus(1) ?: return@mapNotNull null
                val encoded = match.groupValues[2].trim().removeSurrounding("\\\"")
                val decoded = runCatching { java.util.Base64.getDecoder().decode(encoded).toString(Charsets.UTF_8) }.getOrNull()
                if (decoded.isNullOrBlank()) null else index to decoded
            }.toMap()
        val sheetMatches = Regex("""<sheet\b([^>]*)/?>""").findAll(workbook).toList()
        if (sheetMatches.isEmpty()) {
            val fallback = readDocument(bytes)
            return listOf(XlsxSheet("Sheet1", fallback.rows, fallback.formats, columnWidths = fallback.columnWidths, rowHeights = fallback.rowHeights, mergedCells = fallback.mergedCells))
        }
        val sharedXml = entries["xl/sharedStrings.xml"]?.toString(Charsets.UTF_8).orEmpty()
        val stylesXml = entries["xl/styles.xml"]?.toString(Charsets.UTF_8).orEmpty()
        val result = sheetMatches.mapIndexedNotNull { index, match ->
            val attrs = match.groupValues[1]
            val name = Regex("""name="([^"]+)"""").find(attrs)?.groupValues?.get(1)?.let(::decode)
                ?: "Sheet" + (index + 1)
            val rid = Regex("""r:id="([^"]+)"""").find(attrs)?.groupValues?.get(1)
                ?: return@mapIndexedNotNull null
            val target = relMap[rid] ?: return@mapIndexedNotNull null
            val sheetXml = entries[target]?.toString(Charsets.UTF_8)
                ?: return@mapIndexedNotNull null
            val doc = parseSheet(sheetXml, sharedXml, stylesXml)
            XlsxSheet(
                name = name,
                rows = doc.rows,
                formats = doc.formats,
                columnWidths = doc.columnWidths,
                rowHeights = doc.rowHeights,
                mergedCells = doc.mergedCells,
                hidden = Regex("""state="(hidden|veryHidden)"""").containsMatchIn(attrs),
                protected = Regex("""<sheetProtection\b""").containsMatchIn(sheetXml),
                tabColor = Regex("""<tabColor\b[^>]*rgb="(?:FF)?([0-9A-Fa-f]{6})"""")
                    .find(sheetXml)?.groupValues?.get(1)?.let { (0xFF000000L or it.toLong(16)) } ?: 0xFF217346,
                chartMetadata = chartMetadataBySheet[index].orEmpty()
            )
        }
        if (result.isNotEmpty()) return result
        val fallback = readDocument(bytes)
        return listOf(XlsxSheet("Sheet1", fallback.rows, fallback.formats))
    }

    fun writeWorkbook(sheets: List<XlsxSheet>): ByteArray {
        val safeSheets = sheets.ifEmpty { listOf(XlsxSheet("Sheet1", listOf(listOf("")))) }
        val usedNames = mutableSetOf<String>()
        val normalized = safeSheets.mapIndexed { index, sheet ->
            val baseName = sheet.name.trim()
                .map { if (it in charArrayOf('\\', '/', '?', '*', '[', ']', ':')) '_' else it }
                .joinToString("")
                .removePrefix("'").removeSuffix("'").trim()
                .ifBlank { "Sheet" + (index + 1) }
                .take(31)
            var uniqueName = baseName
            var suffix = 2
            while (!usedNames.add(uniqueName.lowercase())) {
                val ending = " ($suffix)"
                uniqueName = baseName.take(31 - ending.length) + ending
                suffix++
            }
            sheet.copy(name = uniqueName)
        }
        val base = write(normalized.first().rows, normalized.first().formats)
        val baseEntries = mutableMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(base)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) baseEntries[entry.name] = zip.readBytes()
                zip.closeEntry()
            }
        }
        val sheetXml = normalized.map { sheet ->
            val bytes = write(sheet.rows, sheet.formats, sheet.mergedCells)
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                var result = ""
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.name == "xl/worksheets/sheet1.xml") result = zip.readBytes().toString(Charsets.UTF_8)
                    zip.closeEntry()
                }
                result
            }
        }
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            val contentTypes = """<?xml version="1.0" encoding="UTF-8"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""" +
                normalized.indices.joinToString("") { """<Override PartName="/xl/worksheets/sheet${it + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""" } +
                """<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/></Types>"""
            add(zip, "[Content_Types].xml", contentTypes)
            add(zip, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
            val sheetsXml = normalized.mapIndexed { index, sheet ->
                """<sheet name="${escape(sheet.name)}" sheetId="${index + 1}" state="${if (sheet.hidden) "hidden" else "visible"}" r:id="rId${index + 1}"/>"""
            }.joinToString("")
            val chartDefinedNames = normalized.mapIndexedNotNull { index, sheet ->
                if (sheet.chartMetadata.isBlank()) null else {
                    val encoded = java.util.Base64.getEncoder().encodeToString(sheet.chartMetadata.toByteArray(Charsets.UTF_8))
                    """<definedName name="AksaraChart_\${index + 1}">"$encoded"</definedName>"""
                }
            }.joinToString("")
            val definedNamesXml = if (chartDefinedNames.isEmpty()) "" else "<definedNames>$chartDefinedNames</definedNames>"
            add(zip, "xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets>$sheetsXml</sheets>$definedNamesXml</workbook>""")
            val relationships = normalized.indices.joinToString("") { index ->
                """<Relationship Id="rId${index + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${index + 1}.xml"/>"""
            } + """<Relationship Id="rId${normalized.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>"""
            add(zip, "xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$relationships</Relationships>""")
            add(zip, "xl/styles.xml", baseEntries["xl/styles.xml"]?.toString(Charsets.UTF_8) ?: stylesXml())
            sheetXml.forEachIndexed { index, xml ->
                val sheet = normalized[index]
                val color = sheet.tabColor.toString(16).uppercase().takeLast(8).padStart(8, '0')
                val properties = """<sheetPr><tabColor rgb="$color"/></sheetPr>"""
                val protection = if (sheet.protected) """<sheetProtection sheet="1" objects="1" scenarios="1"/>""" else ""
                val rootEnd = xml.indexOf('>')
                val withProperties = if (rootEnd >= 0) xml.substring(0, rootEnd + 1) + properties +
                    xml.substring(rootEnd + 1) else xml
                val columnsXml = if (sheet.columnWidths.isEmpty()) "" else {
                    val definitions = sheet.columnWidths.toSortedMap().entries.joinToString("") { entry ->
                        val column = entry.key + 1
                        val width = entry.value.coerceIn(48, 320) / 7.0
                        "<col min=\"$column\" max=\"$column\" width=\"" +
                            "%.2f".format(java.util.Locale.US, width) + "\" customWidth=\"1\"/>"
                    }
                    "<cols>$definitions</cols>"
                }
                var withDimensions = if (columnsXml.isNotEmpty()) {
                    withProperties.replace("<sheetData>", columnsXml + "<sheetData>")
                } else withProperties
                if (sheet.rowHeights.isNotEmpty()) {
                    val rowTag = Regex("<row r=\"([0-9]+)\">")
                    withDimensions = rowTag.replace(withDimensions) { match ->
                        val rowNumber = match.groupValues[1].toIntOrNull() ?: 0
                        val dp = sheet.rowHeights[rowNumber - 1] ?: return@replace match.value
                        val points = dp.coerceIn(24, 96) * 0.75
                        "<row r=\"$rowNumber\" ht=\"" +
                            "%.2f".format(java.util.Locale.US, points) + "\" customHeight=\"1\">"
                    }
                }
                val withProtection = if (sheet.protected) {
                    withDimensions.replace("</sheetData>", "</sheetData>" + protection)
                } else withDimensions
                add(zip, "xl/worksheets/sheet${index + 1}.xml", withProtection)
            }
        }
        return output.toByteArray()
    }

    private fun stylesXml() = """<?xml version="1.0" encoding="UTF-8"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<numFmts count="3"><numFmt numFmtId="164" formatCode="#,##0.00"/><numFmt numFmtId="165" formatCode="&quot;Rp&quot; #,##0"/><numFmt numFmtId="166" formatCode="0.00%"/></numFmts>
<fonts count="1"><font><sz val="11"/><name val="Calibri"/></font></fonts>
<fills count="2"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill></fills>
<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="4"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="164" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="165" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/><xf numFmtId="166" fontId="0" fillId="0" borderId="0" xfId="0" applyNumberFormat="1"/></cellXfs>
<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles></styleSheet>"""

    private fun readStyles(xml: String): Map<Int, String> {
        val xfs = Regex("""<cellXfs[^>]*>(.*?)</cellXfs>""", setOf(RegexOption.DOT_MATCHES_ALL)).find(xml)?.groupValues?.get(1).orEmpty()
        return Regex("""<xf\b([^>]*)/?>""").findAll(xfs).mapIndexedNotNull { index, match ->
            val id = Regex("""numFmtId="([0-9]+)"""").find(match.groupValues[1])?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val format = when (id) { 164 -> "Angka"; 165 -> "Rupiah"; 166 -> "Persen"; else -> null }
            if (index == 0 || format == null) null else index to format
        }.toMap()
    }

    private fun readSharedStrings(xml: String): List<String> =
        Regex("""<si\b[^>]*>(.*?)</si>""", setOf(RegexOption.DOT_MATCHES_ALL)).findAll(xml).map { m ->
            Regex("<t[^>]*>(.*?)</t>", setOf(RegexOption.DOT_MATCHES_ALL)).findAll(m.groupValues[1]).joinToString("") { decode(it.groupValues[1]) }
        }.toList()

    private fun columnIndex(name: String): Int { var n = 0; name.forEach { n = n * 26 + (it - 'A' + 1) }; return n }
    private fun columnName(index: Int): String { var n = index; val out = StringBuilder(); while (n > 0) { val r = (n - 1) % 26; out.append(('A'.code + r).toChar()); n = (n - 1) / 26 }; return out.reverse().toString() }
    private fun decode(s: String): String {
        val numericDecoded = Regex("""&#(x[0-9A-Fa-f]+|[0-9]+);""").replace(s) { match ->
            val token = match.groupValues[1]
            val codePoint = if (token.startsWith("x", ignoreCase = true)) token.drop(1).toIntOrNull(16)
                else token.toIntOrNull()
            if (codePoint != null && Character.isValidCodePoint(codePoint)) String(Character.toChars(codePoint))
            else match.value
        }
        return numericDecoded.replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&apos;", "'").replace("&amp;", "&")
    }
    private fun escape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&apos;")
    private fun add(zip: ZipOutputStream, name: String, value: String) { zip.putNextEntry(ZipEntry(name)); zip.write(value.toByteArray(Charsets.UTF_8)); zip.closeEntry() }
}
