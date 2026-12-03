package com.digistudio.exammanta.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.digistudio.exammanta.data.model.SchoolConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.examConfigDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "examguard_school_config"
)

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromStored(value: String?): ThemeMode = when (value?.uppercase()) {
            "LIGHT" -> LIGHT
            "DARK" -> DARK
            else -> SYSTEM
        }
    }
}

class ConfigDataStore(private val context: Context) {

    private object Keys {
        val SCHOOL_NAME = stringPreferencesKey("school_name")
        val LOGO_URI = stringPreferencesKey("logo_uri")
        val ADMIN_PASSWORD = stringPreferencesKey("admin_password")
        val PROCTOR_PASSWORD = stringPreferencesKey("proctor_password")
        val SYNC_ENDPOINT_URL = stringPreferencesKey("sync_endpoint_url")
        val CHEAT_LOG_ENDPOINT_URL = stringPreferencesKey("cheat_log_endpoint_url")
        val OFFLINE_URL_X = stringPreferencesKey("offline_url_x")
        val OFFLINE_URL_XI = stringPreferencesKey("offline_url_xi")
        val OFFLINE_URL_XII = stringPreferencesKey("offline_url_xii")
        val ONLINE_URL_X = stringPreferencesKey("online_url_x")
        val ONLINE_URL_XI = stringPreferencesKey("online_url_xi")
        val ONLINE_URL_XII = stringPreferencesKey("online_url_xii")
        val CONFIG_VERSION = intPreferencesKey("config_version")
        val LAST_SYNC_TIMESTAMP = longPreferencesKey("last_sync_timestamp")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val themeModeFlow: Flow<ThemeMode> = context.examConfigDataStore.data.map { prefs ->
        ThemeMode.fromStored(prefs[Keys.THEME_MODE])
    }

    val configFlow: Flow<SchoolConfig> = context.examConfigDataStore.data.map { prefs ->
        val defaults = SchoolConfig()
        SchoolConfig(
            schoolName = prefs[Keys.SCHOOL_NAME] ?: defaults.schoolName,
            logoUri = prefs[Keys.LOGO_URI]?.takeIf { it.isNotBlank() },
            adminPassword = prefs[Keys.ADMIN_PASSWORD] ?: defaults.adminPassword,
            proctorPassword = prefs[Keys.PROCTOR_PASSWORD] ?: defaults.proctorPassword,
            syncEndpointUrl = prefs[Keys.SYNC_ENDPOINT_URL] ?: defaults.syncEndpointUrl,
            cheatLogEndpointUrl = prefs[Keys.CHEAT_LOG_ENDPOINT_URL] ?: defaults.cheatLogEndpointUrl,
            offlineUrlX = prefs[Keys.OFFLINE_URL_X] ?: defaults.offlineUrlX,
            offlineUrlXI = prefs[Keys.OFFLINE_URL_XI] ?: defaults.offlineUrlXI,
            offlineUrlXII = prefs[Keys.OFFLINE_URL_XII] ?: defaults.offlineUrlXII,
            onlineUrlX = prefs[Keys.ONLINE_URL_X] ?: defaults.onlineUrlX,
            onlineUrlXI = prefs[Keys.ONLINE_URL_XI] ?: defaults.onlineUrlXI,
            onlineUrlXII = prefs[Keys.ONLINE_URL_XII] ?: defaults.onlineUrlXII,
            configVersion = prefs[Keys.CONFIG_VERSION] ?: defaults.configVersion,
            lastSyncTimestamp = prefs[Keys.LAST_SYNC_TIMESTAMP] ?: defaults.lastSyncTimestamp,
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.examConfigDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun saveConfig(config: SchoolConfig) {
        context.examConfigDataStore.edit { prefs ->
            prefs[Keys.SCHOOL_NAME] = config.schoolName.trim().ifEmpty { "MAN KOTA MOJOKERTO" }
            if (config.logoUri.isNullOrBlank()) {
                prefs.remove(Keys.LOGO_URI)
            } else {
                prefs[Keys.LOGO_URI] = config.logoUri
            }
            prefs[Keys.ADMIN_PASSWORD] = config.adminPassword.trim().ifEmpty { "admin123" }
            prefs[Keys.PROCTOR_PASSWORD] = config.proctorPassword.trim().ifEmpty { "123456" }
            prefs[Keys.SYNC_ENDPOINT_URL] = config.syncEndpointUrl.trim()
            prefs[Keys.CHEAT_LOG_ENDPOINT_URL] = config.cheatLogEndpointUrl.trim()
            prefs[Keys.OFFLINE_URL_X] = config.offlineUrlX.trim()
            prefs[Keys.OFFLINE_URL_XI] = config.offlineUrlXI.trim()
            prefs[Keys.OFFLINE_URL_XII] = config.offlineUrlXII.trim()
            prefs[Keys.ONLINE_URL_X] = config.onlineUrlX.trim()
            prefs[Keys.ONLINE_URL_XI] = config.onlineUrlXI.trim()
            prefs[Keys.ONLINE_URL_XII] = config.onlineUrlXII.trim()
            prefs[Keys.CONFIG_VERSION] = config.configVersion
            prefs[Keys.LAST_SYNC_TIMESTAMP] = config.lastSyncTimestamp
        }
    }
}
