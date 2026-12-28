package com.tombytee.fetchup.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tombytee.fetchup.domain.model.AppPreferences
import com.tombytee.fetchup.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.fetchUpDataStore: DataStore<Preferences> by preferencesDataStore(name = "fetchup_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val WIFI_ONLY = booleanPreferencesKey("wifi_only_downloads")
        val MAX_CONCURRENT = intPreferencesKey("max_concurrent_downloads")
        val INCLUDE_PRERELEASES = booleanPreferencesKey("include_prereleases")
        val AUTO_OPEN_INSTALLER = booleanPreferencesKey("auto_open_installer")
        val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check_millis")
        val DISMISSED_UPDATE_TAG = stringPreferencesKey("dismissed_update_tag")
    }

    val preferencesFlow: Flow<AppPreferences> = context.fetchUpDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(androidx.datastore.preferences.core.emptyPreferences())
            else throw ex
        }
        .map { prefs ->
            AppPreferences(
                themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
                    runCatching { ThemeMode.valueOf(raw) }.getOrNull()
                } ?: ThemeMode.SYSTEM,
                autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
                wifiOnlyDownloads = prefs[Keys.WIFI_ONLY] ?: false,
                maxConcurrentDownloads = (prefs[Keys.MAX_CONCURRENT] ?: 3).coerceIn(1, 5),
                includePrereleases = prefs[Keys.INCLUDE_PRERELEASES] ?: false,
                autoOpenInstaller = prefs[Keys.AUTO_OPEN_INSTALLER] ?: false,
                lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK] ?: 0L,
                dismissedUpdateTag = prefs[Keys.DISMISSED_UPDATE_TAG]
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.fetchUpDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.fetchUpDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setWifiOnlyDownloads(enabled: Boolean) {
        context.fetchUpDataStore.edit { it[Keys.WIFI_ONLY] = enabled }
    }

    suspend fun setMaxConcurrentDownloads(count: Int) {
        context.fetchUpDataStore.edit { it[Keys.MAX_CONCURRENT] = count.coerceIn(1, 5) }
    }

    suspend fun setIncludePrereleases(enabled: Boolean) {
        context.fetchUpDataStore.edit { it[Keys.INCLUDE_PRERELEASES] = enabled }
    }

    suspend fun setAutoOpenInstaller(enabled: Boolean) {
        context.fetchUpDataStore.edit { it[Keys.AUTO_OPEN_INSTALLER] = enabled }
    }

    suspend fun setLastUpdateCheckMillis(timestamp: Long) {
        context.fetchUpDataStore.edit { it[Keys.LAST_UPDATE_CHECK] = timestamp }
    }

    suspend fun setDismissedUpdateTag(tag: String?) {
        context.fetchUpDataStore.edit {
            if (tag == null) it.remove(Keys.DISMISSED_UPDATE_TAG)
            else it[Keys.DISMISSED_UPDATE_TAG] = tag
        }
    }
}
