package com.harmanibike.tataoffice

import android.text.Html
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.net.URLDecoder
import java.util.zip.ZipInputStream

data class EpubChapter(val title: String, val text: String)
data class EpubBook(val title: String, val chapters: List<EpubChapter>)

/** Lightweight offline EPUB 2/3 text reader. Images and advanced book styling are not rendered. */
object EpubCodec {
    fun read(input: ByteArray): EpubBook {
        require(input.isNotEmpty()) { "File EPUB kosong." }
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(input)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    require(entries.size < 5000) { "EPUB memiliki terlalu banyak bagian." }
                    entries[entry.name] = zip.readBytes()
                }
                zip.closeEntry()
            }
        }
        val container = entries["META-INF/container.xml"]?.toString(Charsets.UTF_8)
            ?: error("Struktur EPUB tidak valid: container.xml tidak ditemukan.")
        val opfPath = Regex("""<rootfile\\b[^>]*full-path=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(container)?.groupValues?.get(1)
            ?: error("Lokasi metadata buku EPUB tidak ditemukan.")
        val opf = entries[normalizePath(opfPath)]?.toString(Charsets.UTF_8)
            ?: error("Metadata buku EPUB tidak dapat dibaca.")
        val title = Regex("""<(?:dc:)?title\\b[^>]*>(.*?)</(?:dc:)?title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(opf)?.groupValues?.get(1)?.let { plainText(it) }?.takeIf { it.isNotBlank() }
            ?: "Buku EPUB"
        val base = normalizePath(opfPath).substringBeforeLast('/', "")
        val manifest = Regex("""<item\\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(opf).mapNotNull { match ->
            val tag = match.value
            val id = attribute(tag, "id") ?: return@mapNotNull null
            val href = attribute(tag, "href") ?: return@mapNotNull null
            id to normalizePath(listOf(base, decodeHref(href.substringBefore('#'))).filter { it.isNotBlank() }.joinToString("/"))
        }.toMap()
        val spineIds = Regex("""<itemref\\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(opf).mapNotNull {
            attribute(it.value, "idref")
        }.toList()
        val chapters = spineIds.mapNotNull { id ->
            val path = manifest[id] ?: return@mapNotNull null
            val html = entries[path]?.toString(Charsets.UTF_8) ?: return@mapNotNull null
            val heading = Regex("""<h[1-6]\\b[^>]*>(.*?)</h[1-6]>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)?.groupValues?.get(1)?.let { plainText(it) }?.takeIf { it.isNotBlank() }
            val body = extractText(html).trim()
            if (body.isBlank()) null else EpubChapter(heading ?: path.substringAfterLast('/').substringBeforeLast('.'), body)
        }
        require(chapters.isNotEmpty()) { "Tidak ditemukan bab yang dapat dibaca dalam EPUB." }
        return EpubBook(title, chapters)
    }

    private fun attribute(tag: String, name: String): String? =
        Regex("""\\b$name\\s*=\\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
            .find(tag)?.groupValues?.get(1)

    private fun decodeHref(value: String): String = try {
        URLDecoder.decode(value.replace("+", "%2B"), "UTF-8")
    } catch (_: Exception) { value }

    private fun normalizePath(value: String): String {
        val parts = mutableListOf<String>()
        value.replace('\\', '/').split('/').forEach { part ->
            when (part) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(part)
            }
        }
        return parts.joinToString("/")
    }

    private fun plainText(value: String): String = Html.fromHtml(value, Html.FROM_HTML_MODE_LEGACY)
        .toString().replace(Regex("""\\s+"""), " ").trim()

    private fun extractText(xhtml: String): String {
        return try {
            val parser = Xml.newPullParser()
            parser.setInput(ByteArrayInputStream(xhtml.toByteArray(Charsets.UTF_8)), "UTF-8")
            val result = StringBuilder()
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.TEXT, XmlPullParser.CDSECT -> result.append(parser.text)
                    XmlPullParser.START_TAG -> if (parser.name.lowercase() in setOf("br", "p", "div", "li", "h1", "h2", "h3", "h4", "h5", "h6")) {
                        if (result.isNotEmpty() && result.last() != '\\n') result.append('\\n')
                    }
                    XmlPullParser.END_TAG -> if (parser.name.lowercase() in setOf("p", "div", "li", "h1", "h2", "h3", "h4", "h5", "h6")) {
                        if (result.isNotEmpty() && result.last() != '\\n') result.append('\\n')
                    }
                }
                event = parser.next()
            }
            result.toString()
        } catch (_: Exception) {
            Html.fromHtml(xhtml, Html.FROM_HTML_MODE_LEGACY).toString()
        }
    }
}
