package com.hinata.ai.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.palette.graphics.Palette
import com.hinata.ai.accessibility.HinataAccessibilityService
import com.hinata.ai.core.AssistantEngine
import com.hinata.ai.core.AssistantState
import com.hinata.ai.overlay.BubbleService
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
                        onOpenSettings = { showSettings = true },
                        onBubbleOn = { turnBubbleOn() },
                        onBubbleOff = { turnBubbleOff() },
                        onReadScreen = { readScreenAndSummarize() },
                        onOpenAccessibility = { openAccessibilitySettings() }
                    )
                }
            }
        }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun readScreenAndSummarize() {
        val service = HinataAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "पहले Accessibility में HINATA AI चालू करें", Toast.LENGTH_LONG).show()
            return
        }
        val text = service.readScreenText()
        if (text.isBlank()) {
            scope.launch { engine.submit("स्क्रीन पर कोई text नहीं मिला") }
            return
        }
        scope.launch {
            engine.submit(
                "नीचे स्क्रीन का text है। इसका छोटा सा सार (short answer) हिंदी या Hinglish में दो, 3-4 लाइन से ज़्यादा नहीं:\n\n$text"
            )
        }
    }

    private fun turnBubbleOn() {
        if (Settings.canDrawOverlays(this)) {
            startForegroundService(Intent(this, BubbleService::class.java))
        } else {
            Toast.makeText(
                this,
                "Allow 'Display over other apps', then tap Bubble ON again",
                Toast.LENGTH_LONG
            ).show()
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
    }

    private fun turnBubbleOff() {
        stopService(Intent(this, BubbleService::class.java))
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
    onOpenSettings: () -> Unit,
    onBubbleOn: () -> Unit,
    onBubbleOff: () -> Unit,
    onReadScreen: () -> Unit,
    onOpenAccessibility: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    val state by engine.state
    val context = LocalContext.current

    val backgroundBitmap = remember(engine.settings.backgroundUri) {
        val path = engine.settings.backgroundUri
        if (path.isBlank()) null
        else runCatching {
            context.contentResolver.openInputStream(Uri.parse(path))?.use {
                BitmapFactory.decodeStream(it)?.asImageBitmap()
            }
        }.getOrNull()
    }

    Box(Modifier.fillMaxSize()) {
        if (backgroundBitmap != null) {
            Image(
                bitmap = backgroundBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(2.dp)
                    .alpha(0.8f)
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x3305070D), Color(0x550B1220))
                    )
                )
        )

        Column(
            Modifier
                .fillMaxSize()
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

            AvatarOrb(state, avatarPath = engine.settings.avatarUri)
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                items(engine.messages) { msg ->
                    val bg = if (msg.fromUser) Color(0xDD13324A) else Color(0xDD111A2B)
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

            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Type or speak…") },
                    singleLine = true
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = { onSend(input); input = "" }) { Text("Send") }
            }

            Spacer(Modifier.height(10.dp))
            MicButton(onClick = onMic)
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                OutlinedButton(onClick = onStop) { Text("Stop") }
                OutlinedButton(onClick = onReadScreen) { Text("Screen पढ़ो") }
                OutlinedButton(onClick = onBubbleOn) { Text("Bubble ON") }
                OutlinedButton(onClick = onBubbleOff) { Text("Bubble OFF") }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = onOpenAccessibility, modifier = Modifier.fillMaxWidth()) {
                Text("Accessibility चालू करें")
            }
        }
    }
}

@Composable
fun MicButton(onClick: () -> Unit) {
    val glow = rememberInfiniteTransition(label = "mic")
    val alpha by glow.animateFloat(
        initialValue = 0.3f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse),
        label = "micGlow"
    )
    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(Color(0xFF38E8FF).copy(alpha = alpha), Color(0xFF0B1220))
                )
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text("🎤", fontSize = 32.sp)
    }
}

@Composable
fun AvatarOrb(state: AssistantState, avatarPath: String) {
    val transition = rememberInfiniteTransition(label = "orb")
    val pulse by transition.animateFloat(
        initialValue = 0.92f, targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val glowAlpha by transition.animateFloat(
        initialValue = 0.25f, targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(1500), RepeatMode.Reverse),
        label = "glowAlpha"
    )
    val stateColor = when (state) {
        AssistantState.LISTENING -> Color(0xFF38FF9C)
        AssistantState.THINKING -> Color(0xFFFFC857)
        AssistantState.SPEAKING -> Color(0xFF38E8FF)
        AssistantState.IDLE -> Color(0xFF3B5B7A)
    }

    val context = LocalContext.current
    val bitmap = remember(avatarPath) {
        if (avatarPath.isBlank()) null
        else runCatching {
            context.contentResolver.openInputStream(Uri.parse(avatarPath))?.use {
                BitmapFactory.decodeStream(it)
            }
        }.getOrNull()
    }

    val photoColor = remember(bitmap) {
        bitmap?.let { bmp ->
            val palette = Palette.from(bmp).generate()
            Color(palette.getVibrantColor(palette.getDominantColor(0xFF38E8FF.toInt())))
        }
    }
    val glowColor = photoColor ?: stateColor

    Box(
        modifier = Modifier.size(180.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(180.dp)) {
            val r = size.minDimension / 3f * pulse
            val c = Offset(size.width / 2, size.height / 2)
            drawCircle(glowColor.copy(alpha = glowAlpha), radius = r * 1.6f, center = c)
            drawCircle(glowColor.copy(alpha = 0.2f), radius = r * 1.25f, center = c)
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(130.dp).clip(CircleShape)
            )
        } else {
            Canvas(Modifier.size(130.dp)) {
                val r = size.minDimension / 2f * pulse
                val c = Offset(size.width / 2, size.height / 2)
                drawCircle(Brush.radialGradient(listOf(stateColor, Color.Black), center = c, radius = r), radius = r, center = c)
            }
        }
    }
}
