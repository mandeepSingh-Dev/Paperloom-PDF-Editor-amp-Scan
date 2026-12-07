/** Google Play owns the rating UI, quota and result. */
package com.paperloom.pdf.engagement

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.android.gms.tasks.Task
import com.google.android.play.core.review.ReviewManagerFactory
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.library.ToolHistoryRepository
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine

/** Reads successful worker history and atomically claims one review launch. */
@HiltViewModel
internal class PlayReviewViewModel @Inject constructor(
    history: ToolHistoryRepository,
    private val settings: SettingsRepository
) : ViewModel() {
    /** Only successful jobs count. Failed or cancelled jobs never qualify. */
    val eligible = combine(history.observeSuccessfulRuns(), settings.settings) { count, preferences ->
        count >= REVIEW_THRESHOLD && !preferences.playReviewAttempted
    }

    /** Consumes the launch once, even if multiple results resume concurrently. */
    suspend fun claim(): Boolean {
        var claimed = false
        val result = settings.update { preferences ->
            claimed = !preferences.playReviewAttempted
            if (claimed) preferences.copy(playReviewAttempted = true) else preferences
        }
        return claimed && result is AppResult.Success
    }
}

/** Requests the native review sheet only while an eligible result is in the foreground. */
@Composable
internal fun PlayReviewOnResult(resultKey: String?, viewModel: PlayReviewViewModel = hiltViewModel()) {
    val activity = LocalActivity.current
    var resumed by remember(activity) { mutableStateOf(false) }
    LifecycleResumeEffect(activity) {
        resumed = true
        onPauseOrDispose { resumed = false }
    }
    LaunchedEffect(resultKey, resumed, activity, viewModel) {
        if (resultKey != null && resumed && activity != null && viewModel.eligible.first()) {
            requestReview(activity, viewModel)
        }
    }
}

private suspend fun requestReview(activity: Activity, viewModel: PlayReviewViewModel) {
    if (activity.isFinishing || activity.isDestroyed) return
    val manager = runCatching { ReviewManagerFactory.create(activity) }.getOrNull() ?: return
    val request = runCatching { manager.requestReviewFlow() }.getOrNull() ?: return
    val review = request.resultOrNull() ?: return
    if (activity.isFinishing || activity.isDestroyed) return
    if (viewModel.claim()) {
        runCatching { manager.launchReviewFlow(activity, review) }
    }
}

private suspend fun <T> Task<T>.resultOrNull(): T? = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        if (continuation.isActive) continuation.resume(if (task.isSuccessful) task.result else null)
    }
}

private const val REVIEW_THRESHOLD = 3
