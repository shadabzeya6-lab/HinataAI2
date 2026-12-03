package com.hinata.ai.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hinata.ai.data.SecureSettings

@Composable
fun SettingsScreen(settings: SecureSettings, onBack: () -> Unit) {
    var geminiKey by remember { mutableStateOf(settings.geminiKey) }
    var elevenKey by remember { mutableStateOf(settings.elevenKey) }
    var voiceId by remember { mutableStateOf(settings.voiceId) }
    var speed by remember { mutableStateOf(settings.speed) }
    var volume by remember { mutableStateOf(settings.volume) }
    var offline by remember { mutableStateOf(settings.offlineMode) }
    var memoryOn by remember { mutableStateOf(settings.memoryEnabled) }
    var backgroundOn by remember { mutableStateOf(settings.backgroundEnabled) }
    var personality by remember { mutableStateOf(settings.personality) }
    var language by remember { mutableStateOf(settings.language) }
    var avatarUri by remember { mutableStateOf(settings.avatarUri) }
    var bubbleUri by remember { mutableStateOf(settings.bubbleUri) }
    var backgroundUri by remember { mutableStateOf(settings.backgroundUri) }

    val pickAvatar = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            settings.avatarUri = uri.toString()
            avatarUri = uri.toString()
        }
    }

    val pickBubble = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            settings.bubbleUri = uri.toString()
            bubbleUri = uri.toString()
        }
    }

    val pickBackground = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            settings.backgroundUri = uri.toString()
            backgroundUri = uri.toString()
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = geminiKey, onValueChange = { geminiKey = it },
            label = { Text("Gemini API key") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = elevenKey, onValueChange = { elevenKey = it },
            label = { Text("ElevenLabs API key") }, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = voiceId, onValueChange = { voiceId = it },
            label = { Text("ElevenLabs Voice ID") }, modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))
        Text("फ़ोटो", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Button(onClick = { pickAvatar.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text("Avatar की फ़ोटो चुनें")
        }
        Text("चुनी गई: ${if (avatarUri.isBlank()) "कोई नहीं" else "सेट है"}")
        Spacer(Modifier.height(8.dp))
        Button(onClick = { pickBubble.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text("Bubble की फ़ोटो चुनें")
        }
        Text("चुनी गई: ${if (bubbleUri.isBlank()) "कोई नहीं" else "सेट है"}")
        Spacer(Modifier.height(8.dp))
        Button(onClick = { pickBackground.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Text("Background की फ़ोटो चुनें")
        }
        Text("चुनी गई: ${if (backgroundUri.isBlank()) "कोई नहीं" else "सेट है"}")

        Spacer(Modifier.height(16.dp))
        Text("Personality: $personality (playful / caring / formal)")
        Row {
            Button(onClick = { personality = "playful" }) { Text("Playful") }
            Spacer(Modifier.height(0.dp))
            Button(onClick = { personality = "caring" }) { Text("Caring") }
            Button(onClick = { personality = "formal" }) { Text("Formal") }
        }

        Spacer(Modifier.height(16.dp))
        Text("Language: $language")
        Row {
            Button(onClick = { language = "english" }) { Text("English") }
            Button(onClick = { language = "hindi" }) { Text("Hindi") }
            Button(onClick = { language = "hinglish" }) { Text("Hinglish") }
        }

        Spacer(Modifier.height(16.dp))
        Text("Speech speed: ${"%.1f".format(speed)}")
        Slider(value = speed, onValueChange = { speed = it }, valueRange = 0.5f..2.0f)
        Text("Volume: ${"%.1f".format(volume)}")
        Slider(value = volume, onValueChange = { volume = it }, valueRange = 0f..1f)

        Spacer(Modifier.height(16.dp))
        Row { Text("Offline mode"); Switch(checked = offline, onCheckedChange = { offline = it }) }
        Row { Text("Memory on"); Switch(checked = memoryOn, onCheckedChange = { memoryOn = it }) }
        Row { Text("Background service"); Switch(checked = backgroundOn, onCheckedChange = { backgroundOn = it }) }

        Spacer(Modifier.height(20.dp))
        Button(onClick = {
            settings.geminiKey = geminiKey
            settings.elevenKey = elevenKey
            settings.voiceId = voiceId
            settings.speed = speed
            settings.volume = volume
            settings.offlineMode = offline
            settings.memoryEnabled = memoryOn
            settings.backgroundEnabled = backgroundOn
            settings.personality = personality
            settings.language = language
            onBack()
        }, modifier = Modifier.fillMaxWidth()) { Text("Save & Back") }
    }
}
