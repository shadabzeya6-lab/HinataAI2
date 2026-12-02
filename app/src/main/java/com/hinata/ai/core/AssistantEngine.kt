package com.hinata.ai.core

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import com.hinata.ai.ai.GeminiClient
import com.hinata.ai.automation.CommandRouter
import com.hinata.ai.automation.RouteResult
import com.hinata.ai.data.SecureSettings
import com.hinata.ai.voice.Speaker

enum class AssistantState { IDLE, LISTENING, THINKING, SPEAKING }
data class ChatMessage(val fromUser: Boolean, val text: String)

class AssistantEngine(context: Context) {
    val settings = SecureSettings(context)
    private val router = CommandRouter(context)
    private val speaker = Speaker(context, settings)
    private var gemini: GeminiClient? = null

    val messages = mutableStateListOf<ChatMessage>()
    val state = mutableStateOf(AssistantState.IDLE)
    private var pending: RouteResult.NeedsConfirm? = null

    suspend fun submit(input: String) {
        if (input.isBlank()) return
        messages += ChatMessage(true, input)
        state.value = AssistantState.THINKING

        pending?.let { p ->
            pending = null
            val answer = input.trim().lowercase()
            val reply = if (answer == "yes" || answer == "confirm") p.run() else "Cancelled."
            respond(reply)
            return
        }

        when (val routed = router.route(input)) {
            is RouteResult.Handled -> respond(routed.reply)
            is RouteResult.NeedsConfirm -> {
                pending = routed
                respond("${routed.prompt} Say 'yes' to confirm.")
            }
            RouteResult.NotACommand -> respond(askGemini(input))
        }
    }

    private suspend fun askGemini(input: String): String {
        if (settings.offlineMode) return "I'm in offline mode. Only device commands are available."
        val key = settings.geminiKey
        if (key.isBlank()) return "Add your Gemini API key in Settings to enable AI replies."
        val client = gemini ?: GeminiClient(key).also { gemini = it }
        return try {
            client.ask(input)
        } catch (e: Exception) {
            "I couldn't reach Gemini right now: ${e.message}"
        }
    }

    private suspend fun respond(text: String) {
        messages += ChatMessage(false, text)
        state.value = AssistantState.SPEAKING
        runCatching { speaker.speak(text) }
        state.value = AssistantState.IDLE
    }

    fun stopSpeaking() {
        speaker.stop()
        state.value = AssistantState.IDLE
    }

    fun setListening(on: Boolean) {
        state.value = if (on) AssistantState.LISTENING else AssistantState.IDLE
    }

    fun shutdown() = speaker.shutdown()
}
