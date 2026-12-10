package com.harmanibike.tataoffice

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Lightweight DOCX text import/export. Advanced Word formatting is not preserved. */
object DocxCodec {
    fun read(input: ByteArray): String {
        val documentXml = ZipInputStream(ByteArrayInputStream(input)).use { zip ->
            var found: ByteArray? = null
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "word/document.xml") {
                    found = zip.readBytes()
                    break
                }
                zip.closeEntry()
            }
            found ?: error("Struktur word/document.xml tidak ditemukan")
        }
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(documentXml), "UTF-8")
        val result = StringBuilder()
        var event = parser.eventType
        var inText = false
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> if (parser.name == "t") inText = true
                XmlPullParser.TEXT -> if (inText) result.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inText = false
                    "p" -> if (result.isNotEmpty() && result.last() != '\n') result.append('\n')
                }
            }
            event = parser.next()
        }
        return result.toString().trimEnd()
    }

    fun write(text: String, bold: Boolean = false, italic: Boolean = false, fontSizePt: Int = 12, marginMm: Int = 25, underline: Boolean = false, alignment: String = "left", textColorHex: String = "202124", highlight: Boolean = false, lineSpacing: Float = 1.15f): ByteArray {
        val output = ByteArrayOutputStream()
        val marginTwips = marginMm.coerceIn(10, 40) * 57
        ZipOutputStream(output).use { zip ->
            add(zip, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>""")
            add(zip, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>""")
            val properties = buildString {
                if (bold) append("<w:b/>")
                if (italic) append("<w:i/>")
                if (underline) append("<w:u w:val=\"single\"/>")
                val safeColor = textColorHex.replace(Regex("[^0-9A-Fa-f]"), "").take(6).padEnd(6, '0')
                append("<w:color w:val=\"$safeColor\"/>")
                if (highlight) append("<w:highlight w:val=\"yellow\"/>")
                append("<w:sz w:val=\"" + (fontSizePt.coerceIn(8, 36) * 2) + "\"/>")
            }
            val alignmentValue = when (alignment.lowercase()) {
                "center" -> "center"
                "right" -> "right"
                "justify" -> "both"
                else -> "left"
            }
            val lineTwips = (lineSpacing.coerceIn(1.0f, 2.0f) * 240).toInt()
            val paragraphs = text.split("\n").joinToString("") { line ->
                "<w:p><w:pPr><w:jc w:val=\"$alignmentValue\"/><w:spacing w:line=\"$lineTwips\" w:lineRule=\"auto\"/></w:pPr><w:r><w:rPr>$properties</w:rPr><w:t xml:space=\"preserve\">" + escapeXml(line) + "</w:t></w:r></w:p>"
            }
            val document = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
<w:body>$paragraphs<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="$marginTwips" w:right="$marginTwips" w:bottom="$marginTwips" w:left="$marginTwips"/></w:sectPr></w:body>
</w:document>"""
            add(zip, "word/document.xml", document)
        }
        return output.toByteArray()
    }

    private fun add(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun escapeXml(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")
}
