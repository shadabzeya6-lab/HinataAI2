package com.hinata.ai.voice

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class ElevenLabsClient(private val apiKey: String, private val voiceId: String) {

    suspend fun synthesize(text: String): ByteArray = withContext(Dispatchers.IO) {
        val conn = (URL("https://api.elevenlabs.io/v1/text-to-speech/$voiceId")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "audio/mpeg")
            setRequestProperty("xi-api-key", apiKey)
        }
        try {
            val body = JSONObject()
                .put("text", text)
                .put("model_id", "eleven_multilingual_v2")
                .put("voice_settings", JSONObject()
                    .put("stability", 0.45)
                    .put("similarity_boost", 0.8)
                    .put("style", 0.35)
                    .put("use_speaker_boost", true))
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            if (conn.responseCode !in 200..299) throw IOException("ElevenLabs HTTP ${conn.responseCode}")
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }
}
