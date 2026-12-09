package com.harmanibike.tataoffice

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Lightweight DOCX text import/export with embedded inline images. */
data class DocxImage(val bytes: ByteArray, val mimeType: String)
data class DocxTable(val rows: List<List<String>>)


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
        var deletedDepth = -1
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        // Text in tracked deletions/moves should not appear in the current document.
                        "del", "moveFrom" -> if (deletedDepth == -1) deletedDepth = parser.depth
                        "t" -> inText = deletedDepth == -1
                        "tab" -> if (deletedDepth == -1) result.append('\t')
                        "br", "cr" -> if (deletedDepth == -1) result.append('\n')
                    }
                }
                XmlPullParser.TEXT -> if (inText && deletedDepth == -1) result.append(parser.text)
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inText = false
                        "del", "moveFrom" -> if (parser.depth == deletedDepth) deletedDepth = -1
                        "p" -> if (deletedDepth == -1 && result.isNotEmpty() && result.last() != '\n') {
                            result.append('\n')
                        }
                    }
                }
            }
            event = parser.next()
        }
        return result.toString().trimEnd()
    }

    fun write(text: String, bold: Boolean = false, italic: Boolean = false, fontSizePt: Int = 12, marginMm: Int = 25, fontFamily: String = "Arial", images: List<DocxImage> = emptyList(), imageLayout: String = "front", columnCount: Int = 1, underline: Boolean = false, paragraphAlignment: String = "left", lineSpacing: Float = 1.15f, table: DocxTable? = null): ByteArray {
        val output = ByteArrayOutputStream()
        val marginTwips = marginMm.coerceIn(10, 40) * 57
        ZipOutputStream(output).use { zip ->
            add(zip, "[Content_Types].xml", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="xml" ContentType="application/xml"/>
<Default Extension="png" ContentType="image/png"/>
<Default Extension="jpg" ContentType="image/jpeg"/>
<Default Extension="jpeg" ContentType="image/jpeg"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>""")
            add(zip, "_rels/.rels", """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>""")
            val safeFontFamily = escapeXml(fontFamily.trim().ifBlank { "Arial" })
            val properties = buildString {
                append("<w:rFonts w:ascii=\"$safeFontFamily\" w:hAnsi=\"$safeFontFamily\" w:eastAsia=\"$safeFontFamily\" w:cs=\"$safeFontFamily\"/>")
                if (bold) append("<w:b/>")
                if (italic) append("<w:i/>")
                if (underline) append("<w:u w:val=\"single\"/>")
                append("<w:sz w:val=\"" + (fontSizePt.coerceIn(8, 36) * 2) + "\"/>")
            }
            val imageParagraphs = images.mapIndexed { index, image ->
                val ext = if (image.mimeType.equals("image/png", true)) "png" else "jpg"
                val relId = "rId${index + 1}"
                val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size, options)
                val imageWidth = options.outWidth.takeIf { it > 0 } ?: 1
                val imageHeight = options.outHeight.takeIf { it > 0 } ?: 1
                val cx = 5_000_000L
                val cy = (cx * imageHeight / imageWidth).coerceIn(500_000L, 7_500_000L)
                add(zip, "word/media/image${index + 1}.$ext", image.bytes)
                val wrap = if (imageLayout == "beside") """<wp:wrapSquare wrapText="bothSides"/>""" else """<wp:wrapNone/>"""
                val behind = if (imageLayout == "behind") "1" else "0"
                val xOffset = if (imageLayout == "beside") 0L else (index % 2) * 120_000L
                val yOffset = index * 180_000L
                """<w:p><w:r><w:drawing><wp:anchor distT="91440" distB="91440" distL="91440" distR="91440" simplePos="0" relativeHeight="${index + 1}" behindDoc="$behind" locked="0" layoutInCell="1" allowOverlap="1">
<wp:simplePos x="0" y="0"/><wp:positionH relativeFrom="column"><wp:posOffset>$xOffset</wp:posOffset></wp:positionH><wp:positionV relativeFrom="paragraph"><wp:posOffset>$yOffset</wp:posOffset></wp:positionV>
<wp:extent cx="$cx" cy="$cy"/><wp:effectExtent l="0" t="0" r="0" b="0"/>$wrap
<wp:docPr id="${index + 1}" name="Gambar ${index + 1}"/>
<wp:cNvGraphicFramePr><a:graphicFrameLocks noChangeAspect="1"/></wp:cNvGraphicFramePr>
<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
<pic:pic><pic:nvPicPr><pic:cNvPr id="${index + 1}" name="Gambar ${index + 1}"/><pic:cNvPicPr/></pic:nvPicPr>
<pic:blipFill><a:blip r:embed="$relId"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>
<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>
</a:graphicData></a:graphic></wp:anchor></w:drawing></w:r></w:p>"""
            }.joinToString("")
            val alignment = when (paragraphAlignment) {
                "center" -> "center"
                "right" -> "right"
                "both" -> "both"
                else -> "left"
            }
            val lineTwips = (240f * lineSpacing.coerceIn(1.0f, 2.0f)).toInt()
            val paragraphProperties = "<w:pPr><w:jc w:val=\"$alignment\"/><w:spacing w:line=\"$lineTwips\" w:lineRule=\"auto\"/></w:pPr>"
            val paragraphs = text.split("\n").joinToString("") { line ->
                "<w:p>$paragraphProperties<w:r><w:rPr>$properties</w:rPr><w:t xml:space=\"preserve\">" + escapeXml(line) + "</w:t></w:r></w:p>"
            }
            val tableXml = table?.let { source ->
                val safeRows = source.rows.take(30)
                val columnCount = (safeRows.maxOfOrNull { it.size } ?: 0).coerceIn(1, 8)
                val cellWidth = 9000 / columnCount
                val borders = """<w:tblBorders><w:top w:val="single" w:sz="6" w:color="7F8C99"/><w:left w:val="single" w:sz="6" w:color="7F8C99"/><w:bottom w:val="single" w:sz="6" w:color="7F8C99"/><w:right w:val="single" w:sz="6" w:color="7F8C99"/><w:insideH w:val="single" w:sz="4" w:color="B8C2CC"/><w:insideV w:val="single" w:sz="4" w:color="B8C2CC"/></w:tblBorders>"""
                buildString {
                    append("""<w:tbl><w:tblPr><w:tblW w:w="0" w:type="auto"/>$borders</w:tblPr><w:tblGrid>""")
                    repeat(columnCount) { append("""<w:gridCol w:w="$cellWidth"/>""") }
                    append("</w:tblGrid>")
                    safeRows.forEachIndexed { rowIndex, row ->
                        append("<w:tr>")
                        repeat(columnCount) { columnIndex ->
                            val value = escapeXml(row.getOrNull(columnIndex).orEmpty())
                            val shading = if (rowIndex == 0) """<w:shd w:fill="EAF1FB"/>""" else ""
                            append("""<w:tc><w:tcPr><w:tcW w:w="$cellWidth" w:type="dxa"/>$shading</w:tcPr><w:p><w:r><w:t xml:space="preserve">$value</w:t></w:r></w:p></w:tc>""")
                        }
                        append("</w:tr>")
                    }
                    append("</w:tbl>")
                }
            }.orEmpty()
            val relationships = if (images.isEmpty()) "" else buildString {
                append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
                images.forEachIndexed { index, image ->
                    val ext = if (image.mimeType.equals("image/png", true)) "png" else "jpg"
                    append("""<Relationship Id="rId${index + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/image${index + 1}.$ext"/>""")
                }
                append("</Relationships>")
            }
            if (relationships.isNotEmpty()) add(zip, "word/_rels/document.xml.rels", relationships)
            val document = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
<w:body>$imageParagraphs$paragraphs$tableXml<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="$marginTwips" w:right="$marginTwips" w:bottom="$marginTwips" w:left="$marginTwips"/><w:cols w:num="${columnCount.coerceIn(1, 3)}" w:space="425"/></w:sectPr></w:body>
</w:document>"""
            add(zip, "word/document.xml", document)
        }
        return output.toByteArray()
    }

    private fun add(zip: ZipOutputStream, name: String, content: String) {
        add(zip, name, content.toByteArray(Charsets.UTF_8))
    }

    private fun add(zip: ZipOutputStream, name: String, content: ByteArray) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content)
        zip.closeEntry()
    }

    private fun escapeXml(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")
}
