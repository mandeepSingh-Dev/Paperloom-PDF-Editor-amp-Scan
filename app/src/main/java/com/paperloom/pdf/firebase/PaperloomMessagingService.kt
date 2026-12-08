/**
 * Presents foreground Paperloom update notifications. FCM handles background notification payloads.
 */
package com.paperloom.pdf.firebase

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.paperloom.pdf.MainActivity
import com.paperloom.pdf.R
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/** Public FCM topic for optional Paperloom product announcements. */
internal const val UPDATES_TOPIC = "paperloom_updates"

/** Handles FCM messages delivered directly to this process. */
@AndroidEntryPoint
internal class PaperloomMessagingService : FirebaseMessagingService() {

    /** Reconciles the saved topic preference without logging or sending the token to app code. */
    @Inject
    internal lateinit var topicUpdates: TopicUpdates

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        topicUpdates.refresh(tokenChanged = true)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        if (!firebaseServicesAvailable(this) || message.from != "/topics/$UPDATES_TOPIC") return
        val notification = message.notification ?: return
        val allowed = runBlocking { withTimeoutOrNull(PREFERENCE_WAIT_MILLIS) { topicUpdates.optedIn() } }
        if (allowed != true) return
        postUpdate(message, notification)
    }

    private fun postUpdate(message: RemoteMessage, notification: RemoteMessage.Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        createPaperloomUpdatesChannel(this)
        val open = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val pending = PendingIntent.getActivity(this, 0, open, PendingIntent.FLAG_IMMUTABLE)
        val body = notification.body.orEmpty().take(MAX_BODY_LENGTH)
        val alert = NotificationCompat.Builder(this, getString(R.string.paperloom_updates_channel_id))
            .setSmallIcon(R.drawable.ic_paperloom_notification)
            .setContentTitle(notification.title?.take(MAX_TITLE_LENGTH) ?: getString(R.string.app_name))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        val id = message.messageId?.hashCode() ?: message.sentTime.hashCode()
        try {
            NotificationManagerCompat.from(this).notify(id, alert)
        } catch (_: SecurityException) {
            // The system can revoke permission after the check above.
        }
    }

    private companion object {
        const val PREFERENCE_WAIT_MILLIS = 1_000L
        const val MAX_TITLE_LENGTH = 120
        const val MAX_BODY_LENGTH = 500
    }
}

/** Registers Paperloom's product-updates channel on [context]. */
internal fun createPaperloomUpdatesChannel(context: Context) {
    val channel = NotificationChannel(
        context.getString(R.string.paperloom_updates_channel_id),
        context.getString(R.string.paperloom_updates_channel_title),
        NotificationManager.IMPORTANCE_DEFAULT
    )
    context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
}
