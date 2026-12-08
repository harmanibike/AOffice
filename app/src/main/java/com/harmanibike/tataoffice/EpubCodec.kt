package com.harmanibike.tataoffice

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/**
 * Lightweight EPUB text extractor. It follows the OPF spine order when available
 * and intentionally extracts readable text rather than attempting full CSS layout.
 */
object EpubCodec {
    fun readText(bytes: ByteArray): String {
        require(bytes.isNotEmpty()) { "File EPUB kosong." }
        val entries = linkedMapOf<String, ByteArray>()
        var total = 0L
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (!entry.isDirectory) {
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = zip.read(buffer)
                        if (count <= 0) break
                        total += count
                        require(total <= 40L * 1024 * 1024) { "EPUB terlalu besar untuk dibuka di perangkat." }
                        output.write(buffer, 0, count)
                    }
                    entries[entry.name.replace('\\\\', '/')] = output.toByteArray()
                }
                zip.closeEntry()
            }
        }
        require(entries.isNotEmpty()) { "Struktur EPUB tidak valid." }

        val opfPath = entries.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
        val orderedPaths = if (opfPath != null) {
            val opf = entries[opfPath]?.toString(Charsets.UTF_8).orEmpty()
            val manifest = Regex("""<item\\b([^>]+)>""", RegexOption.IGNORE_CASE)
                .findAll(opf).associate { match ->
                    val attrs = match.groupValues[1]
                    val id = Regex("""id=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(attrs)?.groupValues?.get(1).orEmpty()
                    val href = Regex("""href=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(attrs)?.groupValues?.get(1).orEmpty()
                    id to href
                }
            val spineIds = Regex("""<itemref\\b[^>]*idref=["']([^"']+)["'][^>]*/?>""", RegexOption.IGNORE_CASE)
                .findAll(opf).map { it.groupValues[1] }.toList()
            val base = opfPath.substringBeforeLast('/', "")
            spineIds.mapNotNull { id ->
                manifest[id]?.let { href ->
                    val decoded = href.substringBefore('#').replace("%20", " ")
                    normalizePath(if (base.isBlank()) decoded else "$base/$decoded")
                }
            }.filter { entries.containsKey(it) }
        } else emptyList()

        val chapterPaths = (orderedPaths + entries.keys.filter {
            it.endsWith(".xhtml", true) || it.endsWith(".html", true) || it.endsWith(".htm", true)
        }).distinct()
        val chapters = chapterPaths.mapNotNull { path ->
            entries[path]?.toString(Charsets.UTF_8)?.let(::htmlToText)?.takeIf { it.isNotBlank() }
        }
        val result = chapters.joinToString("\\n\\n").trim()
        require(result.isNotBlank()) { "Tidak ditemukan teks bab yang dapat dibaca di EPUB ini." }
        return result
    }

    private fun normalizePath(path: String): String {
        val parts = mutableListOf<String>()
        path.split('/').forEach { part ->
            when (part) {
                "", "." -> Unit
                ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                else -> parts.add(part)
            }
        }
        return parts.joinToString("/")
    }

    private fun htmlToText(html: String): String {
        return html
            .replace(Regex("(?is)<(script|style|head|svg|noscript)\\b[^>]*>.*?</\\1>"), " ")
            .replace(Regex("(?i)<br\\s*/?>|</(p|div|section|article|h[1-6]|li|tr|blockquote)\\s*>"), "\\n")
            .replace(Regex("(?i)</td\\s*>"), "  ")
            .replace(Regex("<[^>]+>"), " ")
            .replace("&nbsp;", " ").replace("&#160;", " ")
            .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&quot;", "\"").replace("&apos;", "'").replace("&#39;", "'")
            .replace(Regex("&#(\\d+);")) { it.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: "" }
            .replace(Regex("&#x([0-9a-fA-F]+);")) { it.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: "" }
            .replace(Regex("[\\t\\x0B\\f\\r ]+"), " ")
            .replace(Regex(" *\\n *"), "\\n")
            .replace(Regex("\\n{3,}"), "\\n\\n")
            .trim()
    }
}
