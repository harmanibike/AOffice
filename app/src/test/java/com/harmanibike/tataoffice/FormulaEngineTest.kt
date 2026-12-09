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
    fun ifsReturnsFirstMatchingResult() {
        assertEquals("Sedang", evaluate("=IFS(C2>=30,\\"Tinggi\\",C2>=10,\\"Sedang\\",TRUE,\\"Rendah\\")"))
    }

    @Test
    fun ifsReturnsNAWhenNoConditionMatches() {
        assertEquals("#N/A", evaluate("=IFS(C2>100,\\"Tinggi\\",C2<0,\\"Rendah\\")"))
    }

    @Test
    fun switchReturnsMatchingCaseOrDefault() {
        assertEquals("East", evaluate("=SWITCH(B2,\\"Timur\\",\\"East\\",\\"Barat\\",\\"West\\",\\"Other\\")"))
        assertEquals("Other", evaluate("=SWITCH(B2,\\"Utara\\",\\"North\\",\\"Other\\")"))
    }

    @Test
    fun ifnaHandlesOnlyNotAvailableErrors() {
        assertEquals("Tidak ditemukan", evaluate("=IFNA(MATCH(\\"X\\",A2:A5,0),\\"Tidak ditemukan\\")"))
        assertEquals("20", evaluate("=IFNA(C3,0)"))
    }

    @Test
    fun ifAcceptsBooleanCellValues() {
        assertEquals("Lulus", evaluate("=IF(1,\\"Lulus\\",\\"Gagal\\")"))
    }

    @Test
    fun sumifsReturnsZeroWhenNothingMatches() {
        assertEquals("0", evaluate("=SUMIFS(C2:C5,A2:A5,\"Tidak ada\")"))
    }
}
