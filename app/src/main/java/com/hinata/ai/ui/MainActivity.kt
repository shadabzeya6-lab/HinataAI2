package com.hinata.ai.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hinata.ai.core.AssistantEngine
import com.hinata.ai.core.AssistantState
import com.hinata.ai.ui.SettingsScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var engine: AssistantEngine
    private var recognizer: SpeechRecognizer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) beginRecognition() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        engine = AssistantEngine(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF38E8FF))) {
                var showSettings by remember { mutableStateOf(false) }
                if (showSettings) {
                    SettingsScreen(settings = engine.settings, onBack = { showSettings = false })
                } else {
                    HinataScreen(
                        engine = engine,
                        onMic = { startListening() },
                        onSend = { text -> scope.launch { engine.submit(text) } },
                        onStop = { engine.stopSpeaking() },
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }

    private fun startListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        } else beginRecognition()
    }

    private fun beginRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        val rec = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also { recognizer = it }
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { engine.setListening(true) }
            override fun onResults(results: Bundle?) {
                engine.setListening(false)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) scope.launch { engine.submit(text) }
            }
            override fun onError(error: Int) { engine.setListening(false) }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        rec.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        )
    }

    override fun onDestroy() {
        recognizer?.destroy()
        engine.shutdown()
        super.onDestroy()
    }
}

@Composable
fun HinataScreen(
    engine: AssistantEngine,
    onMic: () -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val state by engine.state

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF05070D), Color(0xFF0B1220))))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("HINATA AI", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7FF3FF))
            OutlinedButton(onClick = onOpenSettings) { Text("Settings") }
        }
        Text(
            state.name.lowercase().replaceFirstChar { it.uppercase() },
            color = Color(0xFF8AA0B8), fontSize = 13.sp
        )

        AvatarOrb(state)
        Spacer(Modifier.height(8.dp))

        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(engine.messages) { msg ->
                val bg = if (msg.fromUser) Color(0xFF13324A) else Color(0xFF111A2B)
                Text(
                    msg.text,
                    color = Color.White,
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .fillMaxWidth()
                        .background(bg, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type or speak… (Hindi, English, Hinglish)") },
                singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { onSend(input); input = "" }) { Text("Send") }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onMic) { Text("🎙 Speak") }
            OutlinedButton(onClick = onStop) { Text("Stop") }
        }
    }
}

@Composable
fun AvatarOrb(state: AssistantState) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by trpackage com.hinata.ai.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.hinata.ai.core.AssistantEngine
import com.hinata.ai.core.AssistantState
import com.hinata.ai.ui.SettingsScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var engine: AssistantEngine
    private var recognizer: SpeechRecognizer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) beginRecognition() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        engine = AssistantEngine(this)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = Color(0xFF38E8FF))) {
                var showSettings by remember { mutableStateOf(false) }
                if (showSettings) {
                    SettingsScreen(settings = engine.settings, onBack = { showSettings = false })
                } else {
                    HinataScreen(
                        engine = engine,
                        onMic = { startListening() },
                        onSend = { text -> scope.launch { engine.submit(text) } },
                        onStop = { engine.stopSpeaking() },
                        onOpenSettings = { showSettings = true }
                    )
                }
            }
        }
    }

    private fun startListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        } else beginRecognition()
    }

    private fun beginRecognition() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return
        val rec = recognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also { recognizer = it }
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { engine.setListening(true) }
            override fun onResults(results: Bundle?) {
                engine.setListening(false)
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!text.isNullOrBlank()) scope.launch { engine.submit(text) }
            }
            override fun onError(error: Int) { engine.setListening(false) }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        rec.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-IN")
        )
    }

    override fun onDestroy() {
        recognizer?.destroy()
        engine.shutdown()
        super.onDestroy()
    }
}

@Composable
fun HinataScreen(
    engine: AssistantEngine,
    onMic: () -> Unit,
    onSend: (String) -> Unit,
    onStop: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val state by engine.state

    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF05070D), Color(0xFF0B1220))))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("HINATA AI", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7FF3FF))
            OutlinedButton(onClick = onOpenSettings) { Text("Settings") }
        }
        Text(
            state.name.lowercase().replaceFirstChar { it.uppercase() },
            color = Color(0xFF8AA0B8), fontSize = 13.sp
        )

        AvatarOrb(state)
        Spacer(Modifier.height(8.dp))

        LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
            items(engine.messages) { msg ->
                val bg = if (msg.fromUser) Color(0xFF13324A) else Color(0xFF111A2B)
                Text(
                    msg.text,
                    color = Color.White,
                    modifier = Modifier
                        .padding(vertical = 4.dp)
                        .fillMaxWidth()
                        .background(bg, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                )
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Type or speak… (Hindi, English, Hinglish)") },
                singleLine = true
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { onSend(input); input = "" }) { Text("Send") }
        }
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(onClick = onMic) { Text("🎙 Speak") }
            OutlinedButton(onClick = onStop) { Text("Stop") }
        }
    }
}

@Composable
fun AvatarOrb(state: AssistantState) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val color = when (state) {
        AssistantState.LISTENING -> Color(0xFF38FF9C)
        AssistantState.THINKING -> Color(0xFFFFC857)
        AssistantState.SPEAKING -> Color(0xFF38E8FF)
        AssistantState.IDLE -> Color(0xFF3B5B7A)
    }
    Canvas(Modifier.size(220.dp).padding(8.dp)) {
        val r = size.minDimension / 3f * pulse
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(color.copy(alpha = 0.15f), radius = r * 1.5f, center = c)
        drawCircle(color.copy(alpha = 0.35f), radius = r * 1.2f, center = c)
        drawCircle(Brush.radialGradient(listOf(color, Color.Black), center = c, radius = r), radius = r, center = c)
    }
}ansition.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val color = when (state) {
        AssistantState.LISTENING -> Color(0xFF38FF9C)
        AssistantState.THINKING -> Color(0xFFFFC857)
        AssistantState.SPEAKING -> Color(0xFF38E8FF)
        AssistantState.IDLE -> Color(0xFF3B5B7A)
    }
    Canvas(Modifier.size(220.dp).padding(8.dp)) {
        val r = size.minDimension / 3f * pulse
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(color.copy(alpha = 0.15f), radius = r * 1.5f, center = c)
        drawCircle(color.copy(alpha = 0.35f), radius = r * 1.2f, center = c)
        drawCircle(Brush.radialGradient(listOf(color, Color.Black), center = c, radius = r), radius = r, center = c)
    }
}
