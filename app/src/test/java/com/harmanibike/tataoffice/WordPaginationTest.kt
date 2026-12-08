package com.harmanibike.tataoffice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordPaginationTest {
    private fun assertLossless(text: String, maxChars: Int, linesPerPage: Int) {
        val pages = WordPagination.paginate(text, maxChars, linesPerPage)
        assertTrue(pages.isNotEmpty())
        assertEquals((1..pages.size).toList(), pages.map { it.pageNumber })
        assertEquals(0, pages.first().start)
        assertEquals(text.length, pages.last().endExclusive)
        pages.zipWithNext().forEach { (left, right) ->
            assertEquals(left.endExclusive, right.start)
        }
        assertEquals(text, pages.joinToString(separator = "") { text.substring(it.start, it.endExclusive) })
    }

    @Test
    fun emptyDocumentStillHasOnePage() {
        assertEquals(listOf(WordPageRange(1, 0, 0)), WordPagination.paginate("", 40, 30))
    }

    @Test
    fun wrapsLongParagraphAcrossPagesWithoutLosingCharacters() {
        assertLossless("Satu dua tiga empat lima enam tujuh delapan", 9, 2)
        assertTrue(WordPagination.paginate("Satu dua tiga empat lima enam tujuh delapan", 9, 2).size > 1)
    }

    @Test
    fun preservesBlankLinesAndTrailingNewline() {
        assertLossless("Baris pertama\n\nBaris ketiga\n", 30, 2)
    }

    @Test
    fun handlesWordsLongerThanLineCapacity() {
        assertLossless("superpanjangtanpaspasi kata berikutnya", 5, 3)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroLineCapacity() {
        WordPagination.paginate("teks", 0, 20)
    }
}
