/**
 * Platform text-to-speech and speech audio focus (feature:viewer, P15.6).
 */
package com.paperloom.pdf.feature.viewer.speech

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale

/** Owns one TTS engine and permits only installed voices that do not require a network connection. */
internal class OfflineSpeechEngine(
    context: Context,
    ready: (List<OfflineVoice>, String?) -> Unit,
    ended: (String, Boolean) -> Unit,
    lostFocus: () -> Unit
) {
    private val main = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes)
        .setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener({ change -> if (change < 0) lostFocus() }, main)
        .build()
    private val engine: TextToSpeech
    private var offline = emptyList<Voice>()
    private var closed = false
    private var hasFocus = false

    init {
        engine = TextToSpeech(context) { status ->
            // Post even synchronous initialization callbacks, after [engine] has been assigned.
            main.post { if (!closed) initialize(status, ready) }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) = complete(utteranceId, true)

            @Deprecated("Required by UtteranceProgressListener on older Android speech engines")
            override fun onError(utteranceId: String?) = complete(utteranceId, false)

            override fun onError(utteranceId: String?, errorCode: Int) = complete(utteranceId, false)

            private fun complete(id: String?, success: Boolean) {
                if (id != null) main.post { if (!closed) ended(id, success) }
            }
        })
    }

    /** Requests focus and speaks [text] at [speed], with [id] used to discard stale callbacks. */
    fun speak(text: String, speed: Float, id: String): Boolean {
        if (!hasFocus) hasFocus = audio?.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        return hasFocus && engine.setSpeechRate(speed) == TextToSpeech.SUCCESS &&
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) == TextToSpeech.SUCCESS
    }

    /** @return true when [id] is an available offline voice and the engine accepts it. */
    fun select(id: String): Boolean =
        offline.firstOrNull { it.name == id }?.let { engine.setVoice(it) == TextToSpeech.SUCCESS } == true

    /** Stops synthesized speech and optionally returns audio focus. */
    fun silence(releaseFocus: Boolean = true) {
        engine.stop()
        if (releaseFocus && hasFocus) {
            audio?.abandonAudioFocusRequest(focus)
            hasFocus = false
        }
    }

    /** Releases engine, queued speech and focus. */
    fun close() {
        closed = true
        silence()
        engine.shutdown()
    }

    private fun initialize(status: Int, ready: (List<OfflineVoice>, String?) -> Unit) {
        if (status != TextToSpeech.SUCCESS) {
            ready(emptyList(), null)
            return
        }
        engine.setAudioAttributes(attributes)
        offline = engine.voices.orEmpty()
            .filterNot { voice ->
                voice.isNetworkConnectionRequired || TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in voice.features
            }
            .sortedWith(compareBy({ it.locale.displayName }, { it.name }))
        val deviceLanguage = Locale.getDefault().language
        val defaultVoice = engine.voice?.name
        val active = offline.sortedBy {
            when {
                it.name == defaultVoice -> VoicePriority.DEFAULT
                it.locale.language == deviceLanguage -> VoicePriority.DEVICE_LANGUAGE
                else -> VoicePriority.OTHER
            }
        }.firstOrNull { select(it.name) }?.name
        val variants = offline.groupingBy { it.locale.displayName }.eachCount()
        ready(
            offline.map {
                val language = it.locale.displayName
                OfflineVoice(it.name, language, showVariant = variants[language] != 1)
            },
            active
        )
    }
}

private enum class VoicePriority { DEFAULT, DEVICE_LANGUAGE, OTHER }
