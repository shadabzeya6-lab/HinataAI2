package com.hinata.ai.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class SecureSettings(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "hinata_secure",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var geminiKey: String
        get() = prefs.getString("gemini_key", "") ?: ""
        set(v) { prefs.edit().putString("gemini_key", v.trim()).apply() }

    var elevenKey: String
        get() = prefs.getString("eleven_key", "") ?: ""
        set(v) { prefs.edit().putString("eleven_key", v.trim()).apply() }

    var voiceId: String
        get() = prefs.getString("voice_id", "") ?: ""
        set(v) { prefs.edit().putString("voice_id", v.trim()).apply() }

    var speed: Float
        get() = prefs.getFloat("speed", 1.0f)
        set(v) { prefs.edit().putFloat("speed", v).apply() }

    var volume: Float
        get() = prefs.getFloat("volume", 1.0f)
        set(v) { prefs.edit().putFloat("volume", v).apply() }

    var offlineMode: Boolean
        get() = prefs.getBoolean("offline", false)
        set(v) { prefs.edit().putBoolean("offline", v).apply() }

    var personality: String
        get() = prefs.getString("personality", "playful") ?: "playful"
        set(v) { prefs.edit().putString("personality", v).apply() }

    var language: String
        get() = prefs.getString("language", "hinglish") ?: "hinglish"
        set(v) { prefs.edit().putString("language", v).apply() }

    var memoryEnabled: Boolean
        get() = prefs.getBoolean("memory_on", true)
        set(v) { prefs.edit().putBoolean("memory_on", v).apply() }

    var backgroundEnabled: Boolean
        get() = prefs.getBoolean("background_on", false)
        set(v) { prefs.edit().putBoolean("background_on", v).apply() }

    var avatarUri: String
        get() = prefs.getString("avatar_uri", "") ?: ""
        set(v) { prefs.edit().putString("avatar_uri", v).apply() }

    var bubbleUri: String
        get() = prefs.getString("bubble_uri", "") ?: ""
        set(v) { prefs.edit().putString("bubble_uri", v).apply() }

    var backgroundUri: String
        get() = prefs.getString("background_uri", "") ?: ""
        set(v) { prefs.edit().putString("background_uri", v).apply() }
}
