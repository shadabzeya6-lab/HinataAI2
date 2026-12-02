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
}
