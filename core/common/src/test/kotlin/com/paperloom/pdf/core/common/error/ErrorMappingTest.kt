/**
 * Unit tests for exception → [AppError] mapping and [runCatchingApp] (`core:common`, P2.2).
 */
package com.paperloom.pdf.core.common.error

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.runCatchingApp
import java.io.FileNotFoundException
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ErrorMappingTest {

    private fun codeOf(t: Throwable) = DefaultThrowableMapper.map(t).code

    @Test
    fun mapsStandardExceptions() {
        assertEquals(ErrorCode.FILE_NOT_FOUND, codeOf(FileNotFoundException()))
        assertEquals(ErrorCode.PERMISSION_LOST, codeOf(SecurityException()))
        assertEquals(ErrorCode.OUT_OF_MEMORY, codeOf(OutOfMemoryError()))
        assertEquals(ErrorCode.READ_FAILED, codeOf(IOException("boom")))
        assertEquals(ErrorCode.UNKNOWN, codeOf(IllegalStateException()))
    }

    @Test
    fun detectsFullDiskInCauseChain() {
        val wrapped = IOException("write failed", RuntimeException("write failed: ENOSPC (No space left on device)"))
        assertEquals(ErrorCode.STORAGE_FULL, codeOf(wrapped))
    }

    @Test
    fun keepsCauseForLogging() {
        val e = IOException()
        assertEquals(e, DefaultThrowableMapper.map(e).cause)
    }

    @Test
    fun runCatchingAppWrapsSuccessAndFailure() = runTest {
        assertEquals(AppResult.Success(1), runCatchingApp { 1 })
        val failure = runCatchingApp<Int> { throw FileNotFoundException() }
        assertTrue(failure is AppResult.Failure && failure.error is AppError.FileNotFound)
    }

    @Test(expected = CancellationException::class)
    fun runCatchingAppRethrowsCancellation() = runTest {
        runCatchingApp<Int> { throw CancellationException("cancelled") }
    }

    @Test
    fun everyCodeIdIsUniqueAndWellFormed() {
        val ids = ErrorCode.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { Regex("E\\d{2}").matches(it) })
    }
}
