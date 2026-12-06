/**
 * Non-exported foreground service for PDF narration (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.paperloom.pdf.core.domain.viewer.DocumentSearchRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/** Keeps a user-started read-aloud session running while the app is backgrounded. */
@AndroidEntryPoint
class ReadAloudService : Service() {
    /** In-process bridge for the originating Viewer. */
    @Inject
    lateinit var bridge: ReadAloudBridge

    /** PDF text with glyph bounds, extracted off the main thread. */
    @Inject
    lateinit var repository: DocumentSearchRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val control: (SpeechAction) -> Unit = ::dispatch
    private var media: SpeechMedia? = null
    private var playback: ReadAloudPlayback? = null
    private var owner: Any? = null
    private var lastMediaPhase: SpeechPhase? = null
    private var lastSpeed: Float? = null

    /** The service only accepts explicit in-process start requests and media actions. */
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ReadAloudBridge.START -> startRequest()
            SpeechMedia.PLAY -> dispatch(SpeechAction.Play)
            SpeechMedia.PAUSE -> dispatch(SpeechAction.Pause)
            SpeechMedia.NEXT -> dispatch(SpeechAction.Next)
            SpeechMedia.PREVIOUS -> dispatch(SpeechAction.Previous)
            SpeechMedia.STOP -> dispatch(SpeechAction.Stop)
        }
        if (owner == null) stopSelf(startId)
        return START_NOT_STICKY
    }

    /** No external binding is supported. */
    override fun onBind(intent: Intent?): IBinder? = null

    /** Releases audio and clears the currently attached Viewer when Android stops the service. */
    override fun onDestroy() {
        owner?.let { bridge.publish(it, null) }
        bridge.disconnect(control)
        playback?.close()
        media?.release()
        scope.cancel()
        super.onDestroy()
    }

    private fun startRequest() {
        val presentation = media ?: SpeechMedia(this, control).also { media = it }
        startForeground(SpeechMedia.NOTIFICATION_ID, presentation.notification(SpeechPhase.Loading))
        playback?.close()
        playback = null
        val request = bridge.takeRequest()
        owner = request?.owner
        if (request != null) {
            bridge.connect(control)
            lastMediaPhase = SpeechPhase.Loading
            lastSpeed = 1f
            playback = ReadAloudPlayback(this, scope, repository, request) { publish(request.owner, it) }
                .also { it.begin() }
        } else {
            stopPlayback(preserveError = false)
        }
    }

    private fun dispatch(action: SpeechAction) {
        if (action == SpeechAction.Stop) stopPlayback(preserveError = false)
        else playback?.dispatch(action)
    }

    // Android 13 exempts active media-session playback notifications from POST_NOTIFICATIONS.
    @SuppressLint("MissingPermission")
    private fun publish(forOwner: Any, player: ReadAloudState) {
        if (owner !== forOwner) return
        bridge.publish(forOwner, player)
        if (player.phase == SpeechPhase.Error) {
            stopPlayback(preserveError = true)
        } else if (lastMediaPhase != player.phase || lastSpeed != player.speed) {
            lastMediaPhase = player.phase
            lastSpeed = player.speed
            val notification = media?.notification(player.phase, player.speed)
            if (notification != null) {
                getSystemService(NotificationManager::class.java)?.notify(SpeechMedia.NOTIFICATION_ID, notification)
            }
        }
    }

    private fun stopPlayback(preserveError: Boolean) {
        if (!preserveError) owner?.let { bridge.publish(it, null) }
        owner = null
        bridge.disconnect(control)
        playback?.close()
        playback = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
}
