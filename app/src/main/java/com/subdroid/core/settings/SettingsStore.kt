package com.subdroid.core.settings

import android.content.Context
import android.net.Uri

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("subdroid", Context.MODE_PRIVATE)

    var gameTreeUri: Uri?
        get() = prefs.getString("game_uri", null)?.let(Uri::parse)
        set(value) = prefs.edit().putString("game_uri", value?.toString()).apply()

    var resolution: String
        get() = prefs.getString("resolution", "1280x720") ?: "1280x720"
        set(value) = prefs.edit().putString("resolution", value).apply()

    var fps: Int
        get() = prefs.getInt("fps", 30)
        set(value) = prefs.edit().putInt("fps", value).apply()

    var quality: String
        get() = prefs.getString("quality", "media") ?: "media"
        set(value) = prefs.edit().putString("quality", value).apply()
}
