/**
 * Unit tests for the [AppResult] helpers (`core:common`).
 */
package com.paperloom.pdf.core.common.result

import com.paperloom.pdf.core.common.error.AppError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class AppResultTest {

    private val error = AppError.FileNotFound()
    private val success: AppResult<Int> = AppResult.Success(2)
    private val failure: AppResult<Int> = AppResult.Failure(error)

    @Test
    fun mapTransformsSuccessOnly() {
        assertEquals(AppResult.Success(4), success.map { it * 2 })
        assertSame(failure, failure.map { it * 2 })
    }

    @Test
    fun flatMapStopsAtFirstFailure() {
        assertEquals(AppResult.Success("2"), success.flatMap { AppResult.Success(it.toString()) })
        assertEquals(AppResult.Failure(error), success.flatMap { AppResult.Failure(error) })
        assertSame(failure, failure.flatMap { AppResult.Success(it.toString()) })
    }

    @Test
    fun accessorsAndFold() {
        assertEquals(2, success.getOrNull())
        assertNull(failure.getOrNull())
        assertEquals(error, failure.errorOrNull())
        assertEquals("ok", success.fold({ "ok" }, { "fail" }))
        assertEquals("fail", failure.fold({ "ok" }, { "fail" }))
    }

    @Test
    fun callbacksRunOnMatchingCaseOnly() {
        var seen = ""
        success.onSuccess { seen += "s" }.onFailure { seen += "f" }
        failure.onSuccess { seen += "s" }.onFailure { seen += "f" }
        assertEquals("sf", seen)
    }
}
