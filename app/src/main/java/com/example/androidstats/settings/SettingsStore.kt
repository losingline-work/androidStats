package com.example.androidstats.settings

import android.content.Context

interface SettingsStore {
    fun load(): AppSettings
    fun save(settings: AppSettings)
}

class SharedPreferencesSettingsStore(
    context: Context
) : SettingsStore {
    private val preferences = context.getSharedPreferences("android_stats_settings", Context.MODE_PRIVATE)

    override fun load(): AppSettings {
        val raw = preferences.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return try {
            SettingsCodec.decode(raw)
        } catch (_: Exception) {
            AppSettings()
        }
    }

    override fun save(settings: AppSettings) {
        preferences.edit().putString(KEY_SETTINGS, SettingsCodec.encode(settings)).apply()
    }

    private companion object {
        const val KEY_SETTINGS = "settings"
    }
}
