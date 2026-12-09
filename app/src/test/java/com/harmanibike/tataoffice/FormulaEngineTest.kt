package com.harmanibike.tataoffice

import org.junit.Assert.assertEquals
import org.junit.Test

class FormulaEngineTest {
    private val rows = listOf(
        listOf("Barang", "Wilayah", "Jumlah"),
        listOf("A", "Timur", "10"),
        listOf("B", "Timur", "20"),
        listOf("A", "Barat", "30"),
        listOf("A", "Timur", "40")
    )

    private fun evaluate(formula: String): String? =
        FormulaEngine.evaluateCell(rows + listOf(listOf(formula)), 5, 0)

    @Test
    fun sumifsAddsValuesMatchingMultipleCriteria() {
        assertEquals("50", evaluate("=SUMIFS(C2:C5,A2:A5,\"A\",B2:B5,\"Timur\")"))
    }

    @Test
    fun countifsCountsRowsMatchingMultipleCriteria() {
        assertEquals("2", evaluate("=COUNTIFS(A2:A5,\"A\",B2:B5,\"Timur\")"))
    }

    @Test
    fun averageifsAveragesOnlyMatchingValues() {
        assertEquals("25", evaluate("=AVERAGEIFS(C2:C5,A2:A5,\"A\",B2:B5,\"Timur\")"))
    }

    @Test
    fun maxifsAndMinifsReturnMatchingExtremes() {
        assertEquals("40", evaluate("=MAXIFS(C2:C5,A2:A5,\"A\",B2:B5,\"Timur\")"))
        assertEquals("10", evaluate("=MINIFS(C2:C5,A2:A5,\"A\",B2:B5,\"Timur\")"))
    }

    @Test
    fun sumifsReturnsZeroWhenNothingMatches() {
        assertEquals("0", evaluate("=SUMIFS(C2:C5,A2:A5,\"Tidak ada\")"))
    }
}
