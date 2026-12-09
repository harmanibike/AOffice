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

    @Test
    fun medianAndModeCalculateCentralAndMostFrequentValues() {
        assertEquals("25", evaluate("=MEDIAN(C2:C5)"))
        val data = listOf(listOf("2"), listOf("3"), listOf("3"), listOf("8"), listOf("=MODE(A1:A4)"))
        assertEquals("3", FormulaEngine.evaluateCell(data, 4, 0))
    }

    @Test
    fun sampleAndPopulationStatisticsUseCorrectDenominators() {
        assertEquals("125", evaluate("=VAR.P(C2:C5)"))
        assertEquals("166.66666666666666", evaluate("=VAR.S(C2:C5)"))
        assertEquals("12.909944487358056", evaluate("=STDEV.S(C2:C5)"))
    }

    @Test
    fun commonMathFunctionsEvaluateAndRejectInvalidDomains() {
        assertEquals("15", evaluate("=CEILING(12.1,5)"))
        assertEquals("10", evaluate("=FLOOR(12.1,5)"))
        assertEquals("3", evaluate("=LOG(1000)"))
        assertEquals("2", evaluate("=LOG(8,2)"))
        assertEquals("0", evaluate("=SIGN(0)"))
        assertEquals("#NUM!", evaluate("=LN(-1)"))
    }

    @Test
    fun dateValueConvertsIsoDateToExcelSerial() {
        assertEquals("45292", evaluate("=DATEVALUE(\\"2024-01-01\\")"))
    }

    @Test
    fun timeFunctionsExtractAndNormalizeClockValues() {
        assertEquals("13", evaluate("=HOUR(TIME(13,30,15))"))
        assertEquals("30", evaluate("=MINUTE(TIME(13,30,15))"))
        assertEquals("15", evaluate("=SECOND(TIMEVALUE(\\"13:30:15\\"))"))
        assertEquals("1", evaluate("=HOUR(TIME(25,0,0))"))
        assertEquals("#NUM!", evaluate("=TIME(-1,0,0)"))
    }

    @Test
    fun chooseSelectsAnItemByOneBasedIndex() {
        assertEquals("dua", evaluate("=CHOOSE(2,\"satu\",\"dua\",\"tiga\")"))
        assertEquals("#VALUE!", evaluate("=CHOOSE(0,\"satu\",\"dua\")"))
    }

    @Test
    fun rowAndColumnReferenceFunctionsReturnDimensionsAndPositions() {
        assertEquals("4", evaluate("=ROWS(A2:B5)"))
        assertEquals("2", evaluate("=COLUMNS(A2:B5)"))
        assertEquals("3", evaluate("=ROW(A3)"))
        assertEquals("2", evaluate("=COLUMN(B3)"))
    }

    @Test
    fun xmatchSupportsExactReverseAndApproximateNumericMatches() {
        assertEquals("1", evaluate("=XMATCH(\"A\",A2:A5)"))
        assertEquals("4", evaluate("=XMATCH(\"A\",A2:A5,0,-1)"))
        assertEquals("2", evaluate("=XMATCH(25,C2:C5,-1)"))
        assertEquals("3", evaluate("=XMATCH(25,C2:C5,1)"))
        assertEquals("#N/A", evaluate("=XMATCH(\"Z\",A2:A5)"))
    }

    @Test
    fun xlookupSupportsNearestWildcardAndReverseSearch() {
        assertEquals("B", evaluate("=XLOOKUP(25,C2:C5,A2:A5,\"Tidak\",-1)"))
        assertEquals("A", evaluate("=XLOOKUP(25,C2:C5,A2:A5,\"Tidak\",1)"))
        assertEquals("A", evaluate("=XLOOKUP(\"A*\",A2:A5,C2:C5,\"Tidak\",2)"))
        assertEquals("40", evaluate("=XLOOKUP(\"A\",A2:A5,C2:C5,\"Tidak\",0,-1)"))
        assertEquals("Tidak", evaluate("=XLOOKUP(\"Z\",A2:A5,C2:C5,\"Tidak\")"))
    }

    @Test
    fun addressBuildsAbsoluteAndRelativeA1References() {
        assertEquals("$" + "A" + "$" + "1", evaluate("=ADDRESS(1,1)"))
        assertEquals("C2", evaluate("=ADDRESS(2,3,4)"))
        assertEquals("C$" + "2", evaluate("=ADDRESS(2,3,2)"))
        assertEquals("$" + "C2", evaluate("=ADDRESS(2,3,3)"))
    }

    @Test
    fun absoluteReferencesWorkInCellsRangesAndIndirect() {
        val data = listOf(
            listOf("10", "20"),
            listOf("30", "40"),
            listOf("=\$A\$1+\$B\$2", "=SUM(\$A\$1:\$A\$2)"),
            listOf("=INDIRECT(\"\$A\$2\")", "=SUM(A1:\$B\$2)")
        )
        assertEquals("50", FormulaEngine.evaluateCell(data, 2, 0))
        assertEquals("40", FormulaEngine.evaluateCell(data, 2, 1))
        assertEquals("30", FormulaEngine.evaluateCell(data, 3, 0))
        assertEquals("100", FormulaEngine.evaluateCell(data, 3, 1))
    }

    @Test
    fun lookupFindsNearestLowerValueAndReturnsMatchingVectorItem() {
        assertEquals("B", evaluate("=LOOKUP(25,C2:C5,A2:A5)"))
        assertEquals("20", evaluate("=LOOKUP(20,C2:C5)"))
        assertEquals("#N/A", evaluate("=LOOKUP(5,C2:C5,A2:A5)"))
        assertEquals("#VALUE!", evaluate("=LOOKUP(25,C2:C5,A2:A4)"))
    }

    @Test
    fun textJoinConcatAndTextCleanupFunctionsWork() {
        assertEquals("A-B-A-A", evaluate("=TEXTJOIN(\"-\",TRUE,A2:A5)"))
        assertEquals("ATimurBTimurABaratATimur", evaluate("=CONCAT(A2:B5)"))
        assertEquals("Hello World", evaluate("=PROPER(\"hELLO wORLD\")"))
        assertEquals("hahaha", evaluate("=REPT(\"ha\",3)"))
        assertEquals("ABC", evaluate("=CLEAN(\"A\\u0001B\\u0007C\")"))
        assertEquals("TRUE", evaluate("=EXACT(\"Office\",\"Office\")"))
        assertEquals("FALSE", evaluate("=EXACT(\"Office\",\"office\")"))
        assertEquals("65", evaluate("=CODE(\"A\")"))
        assertEquals("A", evaluate("=CHAR(65)"))
    }


    @Test
    fun databaseFunctionsApplyHeaderBasedAndMultiConditionCriteria() {
        val data = listOf(
            listOf("Barang", "Wilayah", "Jumlah", "", "Wilayah", "Jumlah"),
            listOf("A", "Timur", "10", "", "Timur", ">15"),
            listOf("B", "Timur", "20"),
            listOf("A", "Barat", "30"),
            listOf("A", "Timur", "40"),
            listOf("=DSUM(A1:C5,\"Jumlah\",E1:F2)"),
            listOf("=DCOUNT(A1:C5,3,E1:F2)"),
            listOf("=DAVERAGE(A1:C5,\"Jumlah\",E1:F2)")
        )
        assertEquals("60", FormulaEngine.evaluateCell(data, 5, 0))
        assertEquals("2", FormulaEngine.evaluateCell(data, 6, 0))
        assertEquals("30", FormulaEngine.evaluateCell(data, 7, 0))
        val single = listOf(
            listOf("Barang", "Wilayah", "Jumlah", "", "Wilayah", "Jumlah"),
            listOf("A", "Timur", "10", "", "Timur", ">35"),
            listOf("B", "Timur", "20"),
            listOf("A", "Barat", "30"),
            listOf("A", "Timur", "40"),
            listOf("=DGET(A1:C5,\"Jumlah\",E1:F2)")
        )
        assertEquals("40", FormulaEngine.evaluateCell(single, 5, 0))
    }


    @Test
    fun advancedStatisticalFunctionsReturnExpectedResults() {
        assertEquals("40", evaluate("=LARGE(C2:C5,1)"))
        assertEquals("20", evaluate("=SMALL(C2:C5,2)"))
        assertEquals("2", evaluate("=RANK.EQ(30,C2:C5)"))
        assertEquals("25", evaluate("=PERCENTILE.INC(C2:C5,0.5)"))
        assertEquals("17.5", evaluate("=QUARTILE.INC(C2:C5,1)"))
        assertEquals("10", evaluate("=AVEDEV(C2:C5)"))
        assertEquals("5", evaluate("=COUNTBLANK(D1:D5)"))
        assertEquals("13.333333333333334", evaluate("=HARMEAN(C2:C3)"))
    }


    @Test
    fun correlationAndRegressionFunctionsWorkWithPairedData() {
        val data = listOf(
            listOf("X", "Y"),
            listOf("1", "2"),
            listOf("2", "4"),
            listOf("3", "6"),
            listOf("4", "8"),
            listOf("=CORREL(A2:A5,B2:B5)"),
            listOf("=SLOPE(B2:B5,A2:A5)"),
            listOf("=INTERCEPT(B2:B5,A2:A5)"),
            listOf("=RSQ(B2:B5,A2:A5)"),
            listOf("=DEVSQ(A2:A5)")
        )
        assertEquals("1", FormulaEngine.evaluateCell(data, 5, 0))
        assertEquals("2", FormulaEngine.evaluateCell(data, 6, 0))
        assertEquals("0", FormulaEngine.evaluateCell(data, 7, 0))
        assertEquals("1", FormulaEngine.evaluateCell(data, 8, 0))
        assertEquals("5", FormulaEngine.evaluateCell(data, 9, 0))
    }


    @Test
    fun coreFinancialFunctionsUseExcelCashFlowConventions() {
        assertEquals("-576.1904761904761", evaluate("=PMT(0.1,2,1000)"))
        assertEquals("1000", evaluate("=PV(0.1,2,-576.1904761904761)"))
        assertEquals("231", evaluate("=FV(0.1,2,-100)"))
        assertEquals("173.55371900826447", evaluate("=NPV(0.1,100,100)"))
    }

    @Test
    fun rateIrrAndMirrFinancialFunctionsCalculateReturns() {
        assertEquals(0.1, evaluate("=RATE(2,-576.1904761904761,1000)")!!.toDouble(), 1e-8)
        val irrFlows = listOf(listOf("Kas"), listOf("-100"), listOf("60"), listOf("60"), listOf("=IRR(A2:A4)"))
        assertEquals(0.1306623862918075, FormulaEngine.evaluateCell(irrFlows, 4, 0)!!.toDouble(), 1e-8)
        val cashFlows = listOf(
            listOf("Kas"),
            listOf("-100"),
            listOf("60"),
            listOf("60"),
            listOf("=MIRR(A2:A4,0.1,0.12)")
        )
        val expectedMirr = kotlin.math.sqrt(1.272) - 1.0
        assertEquals(expectedMirr, FormulaEngine.evaluateCell(cashFlows, 4, 0)!!.toDouble(), 1e-8)
    }

    @Test
    fun depreciationFunctionsCalculateExpectedPeriods() {
        assertEquals("100", evaluate("=SLN(1000,100,9)"))
        assertEquals("300", evaluate("=SYD(1000,100,5,1)"))
        assertEquals("400", evaluate("=DDB(1000,100,5,1)"))
        assertEquals(1000.0 * (1.0 - kotlin.math.pow(0.1, 0.2)), evaluate("=DB(1000,100,5,1)")!!.toDouble(), 1e-6)
    }

    @Test
    fun xnpvAndXirrUseActualCashFlowDates() {
        val data = listOf(
            listOf("Cash", "Date"),
            listOf("-1000", "2024-01-01"),
            listOf("1100", "2025-01-01"),
            listOf("=XNPV(0.1,A2:A3,B2:B3)"),
            listOf("=XIRR(A2:A3,B2:B3)")
        )
        assertEquals(0.0, FormulaEngine.evaluateCell(data, 3, 0)!!.toDouble(), 0.02)
        assertEquals(0.1, FormulaEngine.evaluateCell(data, 4, 0)!!.toDouble(), 0.002)
    }

    @Test
    fun extendedMathAndTrigonometryFunctionsMatchExcelExamples() {
        assertEquals("120", evaluate("=FACT(5)"))
        assertEquals("10", evaluate("=COMBIN(5,2)"))
        assertEquals("60", evaluate("=PERMUT(5,3)"))
        assertEquals("6", evaluate("=GCD(24,18,30)"))
        assertEquals("72", evaluate("=LCM(8,9)"))
        assertEquals("-4", evaluate("=EVEN(-3)"))
        assertEquals("-3", evaluate("=ODD(-2)"))
        assertEquals("180", evaluate("=DEGREES(3.141592653589793)"))
        assertEquals("1", evaluate("=SIN(1.5707963267948966)"))
        assertEquals("-2", evaluate("=CEILING.MATH(-2.3)"))
        assertEquals("-3", evaluate("=FLOOR.MATH(-2.3)"))
    }

    @Test
    fun forecastAndProbabilityDistributionFunctionsWork() {
        assertEquals(0.5, evaluate("=NORM.S.DIST(0,TRUE)")!!.toDouble(), 0.00001)
        assertEquals(1.0 / kotlin.math.sqrt(2.0 * Math.PI), evaluate("=NORM.S.DIST(0,FALSE)")!!.toDouble(), 0.00001)
        assertEquals("0.375", evaluate("=BINOM.DIST(2,4,0.5,FALSE)"))
        assertEquals(0.1353352832, evaluate("=POISSON.DIST(0,2,FALSE)")!!.toDouble(), 1e-8)
        val forecastRows = listOf(
            listOf("X", "Y"),
            listOf("1", "3"),
            listOf("2", "5"),
            listOf("3", "7"),
            listOf("4", "=FORECAST.LINEAR(4,B2:B4,A2:A4)")
        )
        assertEquals("9", FormulaEngine.evaluateCell(forecastRows, 4, 1))
    }

    @Test
    fun dynamicArrayApiEvaluatesSequenceUniqueSortAndFilter() {
        assertEquals(
            listOf(listOf("1", "3", "5"), listOf("7", "9", "11")),
            FormulaEngine.evaluateArrayFormula("=SEQUENCE(2,3,1,2)", emptyList())
        )

        val data = listOf(
            listOf("Nama", "Nilai", "Lulus"),
            listOf("Ani", "80", "TRUE"),
            listOf("Budi", "60", "FALSE"),
            listOf("Cici", "90", "TRUE"),
            listOf("Ani", "80", "TRUE")
        )
        assertEquals(
            listOf(listOf("Ani", "80", "TRUE"), listOf("Budi", "60", "FALSE"), listOf("Cici", "90", "TRUE")),
            FormulaEngine.evaluateArrayFormula("=UNIQUE(A2:C5)", data)
        )
        assertEquals(
            listOf(listOf("Budi", "60", "FALSE"), listOf("Ani", "80", "TRUE"), listOf("Ani", "80", "TRUE"), listOf("Cici", "90", "TRUE")),
            FormulaEngine.evaluateArrayFormula("=SORT(A2:C5,2,1)", data)
        )
        assertEquals(
            listOf(listOf("Ani", "80", "TRUE"), listOf("Cici", "90", "TRUE"), listOf("Ani", "80", "TRUE")),
            FormulaEngine.evaluateArrayFormula("=FILTER(A2:C5,C2:C5)", data)
        )
    }

}
