package com.hinata.ai.voice

import android.content.Context
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.speech.tts.TextToSpeech
import com.hinata.ai.data.SecureSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class Speaker(private val context: Context, private val settings: SecureSettings) {

    private var player: MediaPlayer? = null
    @Volatile private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context) { status ->
        ready = status == TextToSpeech.SUCCESS
    }

    suspend fun speak(text: String) {
        val key = settings.elevenKey
        val voice = settings.voiceId
        if (key.isBlank() || voice.isBlank()) {
            speakLocal(text)
            return
        }
        val audio = ElevenLabsClient(key, voice).synthesize(text)
        val file = withContext(Dispatchers.IO) {
            File(context.cacheDir, "hinata_reply.mp3").apply { writeBytes(audio) }
        }
        stopPlayback()
        player = MediaPlayer().apply {
            setDataSource(file.absolutePath)
            prepare()
            playbackParams = PlaybackParams().setSpeed(settings.speed)
            setVolume(settings.volume, settings.volume)
            start()
        }
    }

    private fun speakLocal(text: String) {
        if (!ready) return
        tts.language = Locale.US
        tts.setSpeechRate(settings.speed)
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hinata")
    }

    fun stop() {
        stopPlayback()
        tts.stop()
    }

    private fun stopPlayback() {
        player?.runCatching { stop(); release() }
        player = null
    }

    fun shutdown() {
        stop()
        tts.shutdown()
    }
}
