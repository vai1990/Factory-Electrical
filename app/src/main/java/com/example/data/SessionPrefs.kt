package com.example.data

import android.content.Context

class SessionPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("factory_tracker_prefs", Context.MODE_PRIVATE)

    var activeUserId: String?
        get() = prefs.getString(KEY_ACTIVE_USER_ID, null)
        set(value) {
            prefs.edit().putString(KEY_ACTIVE_USER_ID, value).apply()
        }

    var languageCode: String
        get() = prefs.getString(KEY_LANGUAGE, "en") ?: "en"
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value).apply()
        }

    var syncUrl: String
        get() = prefs.getString(KEY_SYNC_URL, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_SYNC_URL, value.trim()).apply()
        }

    var lastSyncedAt: Long
        get() = prefs.getLong(KEY_LAST_SYNCED_AT, 0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_SYNCED_AT, value).apply()
        }

    var autoTranslateEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_TRANSLATE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_TRANSLATE, value).apply()
        }

    companion object {
        private const val KEY_ACTIVE_USER_ID = "active_user_id"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_SYNC_URL = "sync_url"
        private const val KEY_LAST_SYNCED_AT = "last_synced_at"
        private const val KEY_AUTO_TRANSLATE = "auto_translate"
    }
}
