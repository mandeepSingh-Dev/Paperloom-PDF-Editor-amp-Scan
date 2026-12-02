/**
 * Unit tests for [PageRangeParser] (`core:common`, P3.2).
 */
package com.paperloom.pdf.core.common.pagerange

import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import org.junit.Assert.assertEquals
import org.junit.Test

class PageRangeParserTest {

    private fun pages(text: String, count: Int = 20) = PageRangeParser.parse(text, count)

    private fun assertInvalid(text: String, count: Int = 20) {
        assertEquals(AppResult.Failure(AppError.InvalidRange(maxPage = count)), pages(text, count))
    }

    @Test
    fun singlePage() = assertEquals(AppResult.Success(listOf(7)), pages("7"))

    @Test
    fun rangesAndPagesAreSortedAndMerged() =
        assertEquals(AppResult.Success(listOf(1, 2, 3, 4, 5, 7, 10)), pages("10, 3-5, 1-4, 7, 7"))

    @Test
    fun whitespaceAndEmptyItemsAreIgnored() =
        assertEquals(AppResult.Success(listOf(1, 2, 3, 9)), pages("  1 - 3 ,, 9 , "))

    @Test
    fun enAndEmDashesCountAsHyphens() {
        assertEquals(AppResult.Success(listOf(2, 3, 4)), pages("2–4"))
        assertEquals(AppResult.Success(listOf(2, 3, 4)), pages("2—4"))
    }

    @Test
    fun wholeDocumentRange() = assertEquals(AppResult.Success((1..20).toList()), pages("1-20"))

    @Test
    fun blankIsInvalid() {
        assertInvalid("")
        assertInvalid("   ")
        assertInvalid(",,")
    }

    @Test
    fun outOfBoundsIsInvalid() {
        assertInvalid("0")
        assertInvalid("21")
        assertInvalid("18-21")
    }

    @Test
    fun backwardsRangeIsInvalid() = assertInvalid("5-2")

    @Test
    fun malformedItemsAreInvalid() {
        assertInvalid("abc")
        assertInvalid("1-2-3")
        assertInvalid("-3")
        assertInvalid("3-")
        assertInvalid("1.5")
        assertInvalid("99999999999999999999")
    }

    @Test
    fun documentWithoutPagesRejectsEverything() = assertInvalid("1", count = 0)
}
