/** Periodic local removal of expired Files recovery copies. */
package com.paperloom.pdf.core.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.file.TrashRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/** Prunes the private Trash at most once per normal work interval. */
@HiltWorker
class TrashPruneWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val trash: TrashRepository
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = when (trash.prune()) {
        is AppResult.Success -> Result.success()
        is AppResult.Failure -> Result.retry()
    }
}

/** Registers the one recurring retention job. */
fun scheduleTrashPruning(context: Context) {
    val work = PeriodicWorkRequestBuilder<TrashPruneWorker>(1, TimeUnit.DAYS).build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(TRASH_WORK, ExistingPeriodicWorkPolicy.KEEP, work)
}

private const val TRASH_WORK = "paperloom-trash-retention"
