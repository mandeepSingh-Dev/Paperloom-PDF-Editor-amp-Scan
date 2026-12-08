/**
 * Everything a tool job tells the outside world (`core:work`, P7.5): the progress notification,
 * the "finished" notification, tool history and log lines.
 *
 * Split out of `ToolWorker` so the worker only orchestrates the run (and stays under Detekt's
 * constructor-size limit). Logs carry the tool key and error codes only, never file data (ADR-007).
 */
package com.paperloom.pdf.core.work

import android.app.ActivityManager
import androidx.work.ForegroundInfo
import com.paperloom.pdf.core.analytics.UsageAnalytics
import com.paperloom.pdf.core.analytics.UsageEvent
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.library.ToolHistoryRepository
import com.paperloom.pdf.core.model.library.ToolUsage
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** Reports tool job progress and outcomes. */
@Singleton
class ToolJobReporter @Inject constructor(
    private val notifications: ToolNotifications,
    private val history: ToolHistoryRepository,
    private val time: TimeSource,
    private val logger: Logger,
    private val analytics: UsageAnalytics
) {

    /**
     * Records worker start. [options] identifies optional OCR for scan and grayscale jobs.
     *
     * @param tool the fixed tool ID used for the job.
     */
    fun started(tool: ToolId, options: ToolOptions) {
        analytics.record(UsageEvent.ToolStarted(tool))
        val usesOcr = when (options) {
            is ToolOptions.Scan -> options.ocrScript != null
            is ToolOptions.Grayscale -> options.script != null
            else -> tool == ToolId.Ocr
        }
        if (usesOcr) analytics.record(UsageEvent.OcrStarted(tool))
    }

    /** The foreground notification for job [workId] (see `ToolNotifications.progressInfo`). */
    fun foregroundInfo(workId: UUID, tool: ToolId, progress: ToolProgress?): ForegroundInfo =
        notifications.progressInfo(workId, tool, progress)

    /** Android refused the foreground service (background start on Android 12+); the job goes on. */
    fun foregroundRefused(error: IllegalStateException) {
        logger.w(TAG, error) { "foreground not allowed; continuing in the background" }
    }

    /**
     * A job ended (not cancelled): records it in tool history (for "recently used", P7.2) and
     * posts "finished" / "couldn't finish" when no app screen is visible.
     *
     * @param error the failure, or null on success.
     */
    suspend fun finished(workId: UUID, tool: ToolId, error: AppError?) {
        analytics.record(UsageEvent.ToolFinished(tool, error?.code))
        history.record(ToolUsage(tool.key, time.nowMillis(), succeeded = error == null, errorCode = error?.code?.id))
        if (!isAppOnScreen()) notifications.showFinished(workId, tool, succeeded = error == null)
        logger.i(TAG) { "${tool.key} finished: ${error?.code?.id ?: "ok"}" }
    }

    /**
     * True when one of the app's screens is visible. Needs no extra library: the process's
     * importance is FOREGROUND only while an activity is visible (a running foreground service
     * alone ranks lower, FOREGROUND_SERVICE).
     */
    private fun isAppOnScreen(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }

    /** Constants. */
    private companion object {
        const val TAG = "ToolWorker"
    }
}
