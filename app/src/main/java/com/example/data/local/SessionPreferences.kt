package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.ibosDataStore by preferencesDataStore(name = "ibos_session_prefs")

data class SessionState(
    val userId: String? = null,
    val accessToken: String? = null,
    val keepActive: Boolean = true,
    val currencyCode: String = "ZAR",
    val assistantLanguage: String = "en"
)

class SessionPreferences(private val context: Context) {
    private object Keys {
        val USER_ID = stringPreferencesKey("active_user_id")
        val ACCESS_TOKEN = stringPreferencesKey("supabase_access_token")
        val KEEP_ACTIVE = booleanPreferencesKey("keep_terminal_active")
        val CURRENCY = stringPreferencesKey("currency_code")
        val LANGUAGE = stringPreferencesKey("assistant_language")
    }

    val sessionFlow: Flow<SessionState> = context.ibosDataStore.data.map { prefs ->
        SessionState(
            userId = prefs[Keys.USER_ID],
            accessToken = prefs[Keys.ACCESS_TOKEN],
            keepActive = prefs[Keys.KEEP_ACTIVE] ?: true,
            currencyCode = prefs[Keys.CURRENCY] ?: "ZAR",
            assistantLanguage = prefs[Keys.LANGUAGE] ?: "en"
        )
    }

    suspend fun saveSession(userId: String, accessToken: String?, keepActive: Boolean) {
        context.ibosDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            if (!accessToken.isNullOrBlank()) {
                prefs[Keys.ACCESS_TOKEN] = accessToken
            } else {
                prefs.remove(Keys.ACCESS_TOKEN)
            }
            prefs[Keys.KEEP_ACTIVE] = keepActive
        }
    }

    suspend fun clearSession() {
        context.ibosDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.ACCESS_TOKEN)
        }
    }

    suspend fun setCurrency(code: String) {
        context.ibosDataStore.edit { prefs -> prefs[Keys.CURRENCY] = code }
    }

    suspend fun setLanguage(code: String) {
        context.ibosDataStore.edit { prefs -> prefs[Keys.LANGUAGE] = code }
    }
}
