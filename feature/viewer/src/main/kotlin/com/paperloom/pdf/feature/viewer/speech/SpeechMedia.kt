/**
 * Platform media session and private playback notification (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import com.paperloom.pdf.feature.viewer.R

/** Publishes media controls without exposing PDF titles, text or file references. */
internal class SpeechMedia(private val context: Context, private val onAction: (SpeechAction) -> Unit) {
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val session = MediaSession(context, CHANNEL)

    init {
        manager?.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.viewer_speech_title),
                NotificationManager.IMPORTANCE_LOW
            )
        )
        session.setCallback(object : MediaSession.Callback() {
            override fun onPlay() = onAction(SpeechAction.Play)
            override fun onPause() = onAction(SpeechAction.Pause)
            override fun onSkipToPrevious() = onAction(SpeechAction.Previous)
            override fun onSkipToNext() = onAction(SpeechAction.Next)
            override fun onStop() = onAction(SpeechAction.Stop)
            override fun onCustomAction(action: String, extras: Bundle?) {
                if (action == STOP) onStop()
            }
        })
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, context.getString(R.string.viewer_speech_title))
                .build()
        )
        launchApp()?.let(session::setSessionActivity)
    }

    /** Builds the notification and publishes the corresponding media-session [phase]. */
    fun notification(phase: SpeechPhase, speed: Float = 1f): Notification {
        val playing = phase == SpeechPhase.Playing
        val status = when (phase) {
            SpeechPhase.Loading -> PlaybackState.STATE_BUFFERING
            SpeechPhase.Playing -> PlaybackState.STATE_PLAYING
            SpeechPhase.Paused -> PlaybackState.STATE_PAUSED
            SpeechPhase.Error -> PlaybackState.STATE_ERROR
        }
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(ACTIONS)
                .setState(status, PlaybackState.PLAYBACK_POSITION_UNKNOWN, if (playing) speed else 0f)
                .addCustomAction(STOP, context.getString(R.string.viewer_speech_close), R.drawable.ic_speech_stop)
                .build()
        )
        session.isActive = true
        return Notification.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_speech_volume)
            .setContentTitle(context.getString(R.string.viewer_speech_title))
            .setContentIntent(launchApp())
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setCategory(Notification.CATEGORY_TRANSPORT)
            .setOngoing(playing)
            .setDeleteIntent(intent(STOP))
            .addAction(action(R.drawable.ic_speech_previous, R.string.viewer_speech_previous, PREVIOUS))
            .addAction(
                if (playing) action(R.drawable.ic_speech_pause, R.string.viewer_speech_pause, PAUSE)
                else action(R.drawable.ic_speech_play, R.string.viewer_speech_play, PLAY)
            )
            .addAction(action(R.drawable.ic_speech_next, R.string.viewer_speech_next, NEXT))
            .addAction(action(R.drawable.ic_speech_stop, R.string.viewer_speech_close, STOP))
            .setStyle(
                Notification.MediaStyle().setMediaSession(session.sessionToken).setShowActionsInCompactView(0, 1, 2)
            )
            .build()
    }

    /** Releases the previous session so Android removes its media controls. */
    fun release() {
        session.isActive = false
        session.release()
    }

    private fun launchApp(): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }

    private fun action(icon: Int, label: Int, action: String): Notification.Action =
        Notification.Action.Builder(
            android.graphics.drawable.Icon.createWithResource(context, icon),
            context.getString(label),
            intent(action)
        ).build()

    private fun intent(action: String): PendingIntent = PendingIntent.getService(
        context,
        0,
        Intent(context, ReadAloudService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE
    )

    internal companion object {
        /** Notification channel ID, stable across updates. */
        const val CHANNEL = "paperloom_read_aloud"

        /** Notification ID unique to PDF narration. */
        const val NOTIFICATION_ID = 1_506

        /** Starts or resumes through the media notification. */
        const val PLAY = "com.paperloom.pdf.readaloud.PLAY"

        /** Pauses through the media notification. */
        const val PAUSE = "com.paperloom.pdf.readaloud.PAUSE"

        /** Skips forward through the media notification. */
        const val NEXT = "com.paperloom.pdf.readaloud.NEXT"

        /** Skips back through the media notification. */
        const val PREVIOUS = "com.paperloom.pdf.readaloud.PREVIOUS"

        /** Ends playback through the media notification. */
        const val STOP = "com.paperloom.pdf.readaloud.STOP"

        private val ACTIONS = PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_SKIP_TO_NEXT or PlaybackState.ACTION_STOP
    }
}
