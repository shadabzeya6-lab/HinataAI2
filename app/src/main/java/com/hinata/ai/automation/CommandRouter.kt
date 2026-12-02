package com.hinata.ai.automation

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

sealed class RouteResult {
    data class Handled(val reply: String) : RouteResult()
    data class NeedsConfirm(val prompt: String, val run: () -> String) : RouteResult()
    object NotACommand : RouteResult()
}

class CommandRouter(private val context: Context) {

    fun route(input: String): RouteResult {
        val text = input.trim()
        val lower = text.lowercase()

        return when {
            lower.startsWith("open ") -> openApp(text.substring(5).trim())

            lower.startsWith("youtube ") ||
                (lower.startsWith("play ") && lower.contains(" on youtube")) -> {
                val query = text
                    .replaceFirst(Regex("(?i)^youtube\\s+"), "")
                    .replaceFirst(Regex("(?i)^play\\s+"), "")
                    .replace(Regex("(?i)\\s+on youtube$"), "")
                    .trim()
                openYouTubeSearch(query)
            }

            lower.startsWith("search ") -> openChromeSearch(text.substring(7).trim())

            lower.startsWith("settings ") -> openSettings(lower.substring(9).trim())

            lower.contains("send message") || lower.startsWith("call ") ->
                RouteResult.Handled("Messaging and calling are not enabled in this build yet.")

            else -> RouteResult.NotACommand
        }
    }

    private fun openApp(name: String): RouteResult {
        val pm = context.packageManager
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launch, 0)
        val match = apps.firstOrNull { it.loadLabel(pm).toString().equals(name, ignoreCase = true) }
            ?: apps.firstOrNull { it.loadLabel(pm).toString().contains(name, ignoreCase = true) }
            ?: return RouteResult.Handled("I couldn't find an installed app called $name.")

        val intent = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            ?: return RouteResult.Handled("$name can't be launched.")
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return RouteResult.Handled("Opening $name.")
    }

    private fun openYouTubeSearch(query: String): RouteResult {
        val uri = Uri.parse("https://www.youtube.com/results?search_query=${Uri.encode(query)}")
        val app = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.youtube")
        val target = if (app.resolveActivity(context.packageManager) != null) app
                     else Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return RouteResult.Handled("Searching YouTube for $query.")
    }

    private fun openChromeSearch(query: String): RouteResult {
        val uri = Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
        val chrome = Intent(Intent.ACTION_VIEW, uri).setPackage("com.android.chrome")
        val target = if (chrome.resolveActivity(context.packageManager) != null) chrome
                     else Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return RouteResult.Handled("Searching for $query.")
    }

    private fun openSettings(section: String): RouteResult {
        val action = when {
            section.contains("wifi") -> Settings.ACTION_WIFI_SETTINGS
            section.contains("bluetooth") -> Settings.ACTION_BLUETOOTH_SETTINGS
            section.contains("display") -> Settings.ACTION_DISPLAY_SETTINGS
            section.contains("sound") -> Settings.ACTION_SOUND_SETTINGS
            section.contains("accessibility") -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            section.contains("battery") -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return RouteResult.Handled("Opening $section settings.")
    }
}
