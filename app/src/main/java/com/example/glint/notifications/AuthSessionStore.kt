package com.example.glint.notifications

import android.content.Context

object AuthSessionStore {
    private const val PREFS_NAME = "glint_session"
    private const val KEY_AUTH_TOKEN = "auth_token"
    private const val KEY_PENDING_FCM_TOKEN = "pending_fcm_token"
    private const val KEY_LAST_REGISTERED_FCM_TOKEN = "last_registered_fcm_token"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveAuthToken(context: Context, token: String) {
        prefs(context).edit().putString(KEY_AUTH_TOKEN, token).apply()
    }

    fun getAuthToken(context: Context): String? = prefs(context).getString(KEY_AUTH_TOKEN, null)

    fun clearAuthToken(context: Context) {
        prefs(context).edit().remove(KEY_AUTH_TOKEN).apply()
    }

    fun savePendingFcmToken(context: Context, token: String) {
        prefs(context).edit().putString(KEY_PENDING_FCM_TOKEN, token).apply()
    }

    fun getPendingFcmToken(context: Context): String? = prefs(context).getString(KEY_PENDING_FCM_TOKEN, null)

    fun clearPendingFcmToken(context: Context) {
        prefs(context).edit().remove(KEY_PENDING_FCM_TOKEN).apply()
    }

    fun saveLastRegisteredFcmToken(context: Context, token: String) {
        prefs(context).edit().putString(KEY_LAST_REGISTERED_FCM_TOKEN, token).apply()
    }

    fun getLastRegisteredFcmToken(context: Context): String? =
        prefs(context).getString(KEY_LAST_REGISTERED_FCM_TOKEN, null)
}

