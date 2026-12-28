package com.chiki

import android.content.Context

object ApiKeyStore {
    private const val PREFS = "chiki_prefs"
    private const val KEY_API = "gemini_api_key"

    fun save(context: Context, key: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_API, key.trim())
            .apply()
    }

    fun get(context: Context): String? {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_API, null)
    }
}
