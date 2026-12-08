/**
 * Reconciles the optional public FCM topic against the user's saved notification preference.
 */
package com.paperloom.pdf.firebase

import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.google.firebase.messaging.FirebaseMessaging
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.di.ApplicationScope
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Keeps a single public topic in sync and remembers when an unsubscribe may still be owed.
 *
 * @param context app context, used for channel state and the reconciliation marker.
 * @param settings saved app preferences.
 * @param scope app lifetime scope.
 */
@Singleton
internal class TopicUpdates @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope
) {
    private val mutex = Mutex()
    private var lastApplied: Boolean? = null

    /** Creates the notification channel and observes saved subscription choices. */
    fun start() {
        createPaperloomUpdatesChannel(context)
        scope.launch {
            settings.settings.map { it.receivePaperloomUpdates }.distinctUntilChanged().collect {
                synchronize()
            }
        }
    }

    /**
     * Rechecks the user's choice on resume or after token rotation.
     *
     * @param tokenChanged requests re-subscription after FCM replaces its token.
     */
    fun refresh(tokenChanged: Boolean = false) {
        if (firebaseServicesAvailable(context)) scope.launch { synchronize(tokenChanged) }
    }

    /** Returns whether the owner enabled app updates and Android permits notifications. */
    suspend fun optedIn(): Boolean = settings.settings.first().receivePaperloomUpdates &&
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    private suspend fun synchronize(tokenChanged: Boolean = false) = mutex.withLock {
        val wanted = optedIn()
        if (wanted == lastApplied && (!wanted || !tokenChanged)) return@withLock
        val markers = context.getSharedPreferences(TOPIC_STORE, Context.MODE_PRIVATE)
        val messaging = FirebaseMessaging.getInstance()
        messaging.isAutoInitEnabled = wanted
        if (!wanted && !markers.getBoolean(PENDING_MEMBERSHIP, false)) {
            lastApplied = false
            return@withLock
        }

        if (wanted) markers.edit { putBoolean(PENDING_MEMBERSHIP, true) }
        // Limit the wait so a new opt-out can enqueue an unsubscribe even if Firebase is offline.
        val outcome = withTimeoutOrNull(SUBSCRIPTION_WAIT_MILLIS) {
            runCatchingApp {
                val task = if (wanted) messaging.subscribeToTopic(UPDATES_TOPIC)
                else messaging.unsubscribeFromTopic(UPDATES_TOPIC)
                task.await()
            }
        }
        if (outcome is AppResult.Success) {
            lastApplied = wanted
            if (!wanted) markers.edit { remove(PENDING_MEMBERSHIP) }
        } else {
            // Earlier successes may be stale after a timed-out or retried operation.
            lastApplied = null
        }
    }

    private companion object {
        const val TOPIC_STORE = "paperloom_notification_topic"
        const val PENDING_MEMBERSHIP = "updates_may_be_subscribed"
        const val SUBSCRIPTION_WAIT_MILLIS = 12_000L
    }
}
