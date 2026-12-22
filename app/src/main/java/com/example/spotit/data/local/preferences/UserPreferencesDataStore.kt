package com.example.spotit.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.spotit.BuildConfig
import com.example.spotit.core.common.AppConstants
import com.example.spotit.domain.model.ThemePreference
import com.example.spotit.domain.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = AppConstants.DATASTORE_NAME
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SYNC_ENABLED = booleanPreferencesKey("sync_enabled")
        val SERVER_BASE_URL = stringPreferencesKey("server_base_url")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val FCM_TOKEN = stringPreferencesKey("fcm_token")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.SYSTEM.name
            val theme = runCatching { ThemePreference.valueOf(themeName) }
                .getOrDefault(ThemePreference.SYSTEM)
            UserPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                languageCode = prefs[Keys.LANGUAGE_CODE] ?: "en",
                themePreference = theme,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                syncEnabled = prefs[Keys.SYNC_ENABLED] ?: false,
                serverBaseUrl = prefs[Keys.SERVER_BASE_URL]?.ifBlank { BuildConfig.API_BASE_URL }
                    ?: BuildConfig.API_BASE_URL,
                lastSyncedAt = prefs[Keys.LAST_SYNCED_AT] ?: 0L,
                authToken = prefs[Keys.AUTH_TOKEN] ?: ""
            )
        }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setLanguageCode(code: String) {
        context.dataStore.edit { it[Keys.LANGUAGE_CODE] = code }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.dataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSyncEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SYNC_ENABLED] = enabled }
    }

    suspend fun setServerBaseUrl(url: String) {
        context.dataStore.edit { it[Keys.SERVER_BASE_URL] = url.trim() }
    }

    suspend fun setLastSyncedAt(timestamp: Long) {
        context.dataStore.edit { it[Keys.LAST_SYNCED_AT] = timestamp }
    }

    suspend fun setAuthToken(token: String) {
        context.dataStore.edit { it[Keys.AUTH_TOKEN] = token }
    }

    suspend fun setFcmToken(token: String) {
        context.dataStore.edit { it[Keys.FCM_TOKEN] = token }
    }

    suspend fun getFcmToken(): String? = context.dataStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { it[Keys.FCM_TOKEN] }
        .first()

    suspend fun clearSyncMetadata() {
        context.dataStore.edit {
            it[Keys.LAST_SYNCED_AT] = 0L
        }
    }
}
