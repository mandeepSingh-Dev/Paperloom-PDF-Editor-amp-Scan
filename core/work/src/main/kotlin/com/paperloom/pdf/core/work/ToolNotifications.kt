/**
 * Notifications of background tool jobs (`core:work`, P7.5).
 *
 * Two channels:
 * - **Progress** (low importance, silent): the foreground-service notification while a job runs,
 *   with a progress bar, the step text shared with the Processing screen and a Cancel action.
 *   Android 14+ needs the `dataSync` foreground-service type (BUILD_PLAN §9.3, manifest).
 * - **Finished** (default importance): "Compress finished" / "… couldn't finish", posted only when
 *   the app isn't on screen (the Processing screen already shows the result otherwise).
 *
 * Tapping either opens the app; its back stack (kept across process death by Navigation) brings
 * the user back to the Processing screen, which shows the result. P7.6 may replace this with a
 * deep link to the Result screen. Notifications never contain file names (ADR-007).
 */
package com.paperloom.pdf.core.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolProgress
import com.paperloom.pdf.core.ui.text.asString
import com.paperloom.pdf.core.ui.tool.labelRes
import com.paperloom.pdf.core.ui.tool.stepText
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/** Builds and posts tool notifications. Safe to call from any thread. */
@Singleton
class ToolNotifications @Inject constructor(
    @ApplicationContext private val context: Context,
    private val logger: Logger
) {

    /**
     * The foreground notification for job [workId].
     *
     * @param tool the running tool (its name is the title).
     * @param progress the latest progress, or null before the first report (spinning bar).
     * @return the info for `setForeground` / `getForegroundInfo`.
     */
    fun progressInfo(workId: UUID, tool: ToolId, progress: ToolProgress?): ForegroundInfo {
        ensureChannels()
        val fraction = progress?.fraction
        val notification = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification_tool)
            .setContentTitle(context.getString(tool.labelRes))
            .setContentText(progress.stepText.asString(context))
            .setProgress(PERCENT, fraction?.let { (it * PERCENT).roundToInt() } ?: 0, fraction == null)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openAppIntent())
            .addAction(
                0,
                context.getString(R.string.work_action_cancel),
                WorkManager.getInstance(context).createCancelPendingIntent(workId)
            )
            .build()
        val id = progressId(workId)
        // The service type is only known to Android 10+; older versions take the 2-arg form.
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id, notification)
        }
    }

    /**
     * Posts "finished" / "couldn't finish" for job [workId]. Does nothing without the
     * notification permission (Android 13+) or when the user turned the channel off.
     */
    fun showFinished(workId: UUID, tool: ToolId, succeeded: Boolean) {
        if (!canPost()) return
        ensureChannels()
        val name = context.getString(tool.labelRes)
        val notification = NotificationCompat.Builder(context, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_notification_tool)
            .setContentTitle(context.getString(if (succeeded) R.string.work_done_title else R.string.work_failed_title, name))
            .setContentText(context.getString(if (succeeded) R.string.work_done_body else R.string.work_failed_body))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setContentIntent(openAppIntent())
            .build()
        try {
            // A different id from the progress notification: WorkManager removes that one when the
            // foreground service stops, which could otherwise take this one with it.
            NotificationManagerCompat.from(context).notify(doneId(workId), notification)
        } catch (e: SecurityException) {
            // Permission revoked between the check and the call; the job's result is unaffected.
            logger.w(TAG, e) { "finished notification not allowed" }
        }
    }

    /** True when notifications may be posted (Android 13+ runtime permission, app-level switch). */
    private fun canPost(): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** Creates both channels; cheap and idempotent (Android ignores existing channels). */
    private fun ensureChannels() {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_PROGRESS,
                    context.getString(R.string.work_channel_progress),
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = context.getString(R.string.work_channel_progress_description) },
                NotificationChannel(
                    CHANNEL_DONE,
                    context.getString(R.string.work_channel_done),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = context.getString(R.string.work_channel_done_description) }
            )
        )
    }

    /** Brings the app's task to the front (or starts it), like tapping the launcher icon. */
    private fun openAppIntent(): PendingIntent? {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return null
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return PendingIntent.getActivity(
            context,
            0,
            launch,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private fun progressId(workId: UUID): Int = workId.hashCode()

    private fun doneId(workId: UUID): Int = workId.hashCode() xor DONE_ID_SALT

    /** Constants. */
    private companion object {
        const val CHANNEL_PROGRESS = "tool_progress"
        const val CHANNEL_DONE = "tool_done"
        const val PERCENT = 100
        const val TAG = "ToolNotifications"

        /** Flips bits so the finished notification never shares the progress notification's id. */
        const val DONE_ID_SALT = 0x5A5A5A5A
    }
}
