package com.harmanibike.tataoffice

/**
 * Stable text offsets for a future multi-page Word editor.
 *
 * The pagination model never rewrites document text: every page is represented
 * by a half-open range into the original string. Layout metrics are supplied by
 * the caller so the same model can be tested without Android UI dependencies.
 */
data class WordPageRange(
    val pageNumber: Int,
    val start: Int,
    val endExclusive: Int
) {
    init {
        require(pageNumber >= 1)
        require(start >= 0)
        require(endExclusive >= start)
    }
}

object WordPagination {
    /**
     * Paginates text using a predictable character-width approximation.
     * This is a model/layout primitive, not a substitute for Compose's measured
     * glyph layout. Newlines and all whitespace remain inside the returned ranges.
     */
    fun paginate(
        text: String,
        maxCharsPerLine: Int,
        linesPerPage: Int
    ): List<WordPageRange> {
        require(maxCharsPerLine > 0) { "maxCharsPerLine must be positive" }
        require(linesPerPage > 0) { "linesPerPage must be positive" }

        if (text.isEmpty()) return listOf(WordPageRange(1, 0, 0))

        val lineRanges = mutableListOf<Pair<Int, Int>>()
        var paragraphStart = 0

        while (paragraphStart < text.length) {
            val newline = text.indexOf('\n', paragraphStart)
            val paragraphEnd = if (newline >= 0) newline else text.length

            if (paragraphStart == paragraphEnd) {
                lineRanges += paragraphStart to (if (newline >= 0) newline + 1 else paragraphEnd)
            } else {
                var lineStart = paragraphStart
                while (lineStart < paragraphEnd) {
                    val hardEnd = minOf(lineStart + maxCharsPerLine, paragraphEnd)
                    var lineEnd = hardEnd
                    if (hardEnd < paragraphEnd) {
                        val breakAt = text.lastIndexOf(' ', hardEnd - 1).takeIf { it >= lineStart }
                            ?: text.lastIndexOf('\t', hardEnd - 1).takeIf { it >= lineStart }
                        if (breakAt != null) lineEnd = breakAt + 1
                    }
                    if (lineEnd <= lineStart) lineEnd = hardEnd
                    if (lineEnd == paragraphEnd && newline >= 0) {
                        lineRanges += lineStart to (newline + 1)
                    } else {
                        lineRanges += lineStart to lineEnd
                    }
                    lineStart = lineEnd
                }
            }

            if (newline < 0) break
            paragraphStart = newline + 1
            if (paragraphStart == text.length) {
                lineRanges += text.length to text.length
                break
            }
        }

        return lineRanges.chunked(linesPerPage).mapIndexed { index, lines ->
            WordPageRange(index + 1, lines.first().first, lines.last().second)
        }
    }
}
