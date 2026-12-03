package com.hinata.ai.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

class GeminiClient(private val apiKey: String) {

    private val history = ArrayDeque<Pair<String, String>>()

    suspend fun ask(userText: String): String = withContext(Dispatchers.IO) {
        history.addLast("user" to userText)
        while (history.size > 30) history.removeFirst()

        val contents = JSONArray()
        history.forEach { (role, text) ->
            contents.put(
                JSONObject()
                    .put("role", role)
                    .put("parts", JSONArray().put(JSONObject().put("text", text)))
            )
        }

        val body = JSONObject()
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(
                JSONObject().put("text", SYSTEM_PROMPT)
            )))
            .put("contents", contents)

        val conn = (URL("$ENDPOINT/$MODEL:generateContent").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", apiKey)
        }

        try {
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            if (code !in 200..299) {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() } ?: ""
                throw IOException("Gemini HTTP $code: $err")
            }
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            val reply = JSONObject(raw)
                .getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts")
                .getJSONObject(0).getString("text")
            history.addLast("model" to reply)
            reply
        } finally {
            conn.disconnect()
        }
    }

    fun clear() = history.clear()

    companion object {
        private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models"
        private const val MODEL = "gemini-2.5-flash"
        private const val SYSTEM_PROMPT =
            "You are HINATA, a friendly, expressive, futuristic female AI assistant. " +
            "Reply in the same language mix the user uses: English, Hindi, or Hinglish. " +
            "Keep voice replies short and natural. For code, give complete, correct code in a fenced block."
    }
}
