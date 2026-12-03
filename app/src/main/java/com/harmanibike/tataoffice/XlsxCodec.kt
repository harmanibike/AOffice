package com.harmanibike.tataoffice

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Basic first-sheet XLSX import/export. Cell values are preserved as text; formulas/styles are not. */
object XlsxCodec {
    fun read(bytes: ByteArray): List<List<String>> {
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory && (entry.name == "xl/worksheets/sheet1.xml" || entry.name == "xl/sharedStrings.xml")) {
                    entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
                }
                zip.closeEntry()
            }
        }
        val sheet = entries["xl/worksheets/sheet1.xml"] ?: error("Sheet pertama XLSX tidak ditemukan")
        val shared = entries["xl/sharedStrings.xml"]?.let(::readSharedStrings).orEmpty()
        val result = sortedMapOf<Int, MutableMap<Int, String>>()
        val rowRegex = Regex("<row\\b[^>]*>(.*?)</row>", setOf(RegexOption.DOT_MATCHES_ALL))
        val cellRegex = Regex("<c\\b([^>]*)>(.*?)</c>", setOf(RegexOption.DOT_MATCHES_ALL))
        for (rowMatch in rowRegex.findAll(sheet)) {
            val rowNumber = Regex("""\br="[^0-9]*([0-9]+)"""").find(rowMatch.value)?.groupValues?.get(1)?.toIntOrNull() ?: (result.size + 1)
            val cells = result.getOrPut(rowNumber) { sortedMapOf() }
            for (cellMatch in cellRegex.findAll(rowMatch.groupValues[1])) {
                val reference = Regex("""\br="([A-Z]+)[0-9]+"""").find(cellMatch.groupValues[1])?.groupValues?.get(1) ?: continue
                val column = columnIndex(reference)
                val type = Regex("""\bt="([^"]+)"""").find(cellMatch.groupValues[1])?.groupValues?.get(1)
                val body = cellMatch.groupValues[2]
                val raw = if (type == "inlineStr") {
                    Regex("<t(?:\\s[^>]*)?>(.*?)</t>", setOf(RegexOption.DOT_MATCHES_ALL))
                        .findAll(body).joinToString("") { decode(it.groupValues[1]) }
                } else Regex("<v>(.*?)</v>", setOf(RegexOption.DOT_MATCHES_ALL)).find(body)?.groupValues?.get(1)?.let(::decode).orEmpty()
                val formula = Regex("<f(?:\\s[^>]*)?>(.*?)</f>", setOf(RegexOption.DOT_MATCHES_ALL))
                    .find(body)?.groupValues?.get(1)?.let(::decode)
                cells[column] = if (formula != null) "=$formula"
                    else if (type == "s") shared.getOrNull(raw.toIntOrNull() ?: -1).orEmpty() else raw
            }
        }
        if (result.isEmpty()) return listOf(listOf(""))
        val maxRow = result.lastKey()
        val maxCol = result.values.maxOfOrNull { it.keys.maxOrNull() ?: 0 } ?: 1
        return (1..maxRow).map { row -> (1..maxCol).map { col -> result[row]?.get(col).orEmpty() } }
    }

    fun write(rows: List<List<String>>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            add(zip, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>""")
            add(zip, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""")
            add(zip, "xl/workbook.xml", """<?xml version="1.0" encoding="UTF-8"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets></workbook>""")
            add(zip, "xl/_rels/workbook.xml.rels", """<?xml version="1.0" encoding="UTF-8"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>""")
            val sheetRows = rows.mapIndexed { rowIndex, row ->
                val cells = row.mapIndexed { colIndex, value ->
                    val ref = columnName(colIndex + 1) + (rowIndex + 1)
                    if (value.trim().startsWith("=")) {
                        val formula = value.trim().drop(1)
                        val cached = FormulaEngine.evaluateCell(rows, rowIndex, colIndex)?.toDoubleOrNull() ?: 0.0
                        "<c r=\"$ref\"><f>${escape(formula)}</f><v>$cached</v></c>"
                    } else {
                        "<c r=\"$ref\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${escape(value)}</t></is></c>"
                    }
                }.joinToString("")
                "<row r=\"${rowIndex + 1}\">$cells</row>"
            }.joinToString("")
            add(zip, "xl/worksheets/sheet1.xml", """<?xml version="1.0" encoding="UTF-8"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$sheetRows</sheetData></worksheet>""")
        }
        return output.toByteArray()
    }

    private fun readSharedStrings(xml: String): List<String> =
        Regex("<si\\b[^>]*>(.*?)</si>", setOf(RegexOption.DOT_MATCHES_ALL)).findAll(xml).map { match ->
            Regex("<t(?:\\s[^>]*)?>(.*?)</t>", setOf(RegexOption.DOT_MATCHES_ALL))
                .findAll(match.groupValues[1]).joinToString("") { decode(it.groupValues[1]) }
        }.toList()

    private fun columnIndex(name: String): Int {
        var value = 0
        name.forEach { value = value * 26 + (it - 'A' + 1) }
        return value
    }

    private fun columnName(index: Int): String {
        var n = index
        val result = StringBuilder()
        while (n > 0) {
            val remainder = (n - 1) % 26
            result.append(('A'.code + remainder).toChar())
            n = (n - 1) / 26
        }
        return result.reverse().toString()
    }

    private fun decode(value: String): String = value
        .replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
        .replace("&apos;", "'").replace("&amp;", "&")

    private fun escape(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")

    private fun add(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }
}
