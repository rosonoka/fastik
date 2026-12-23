package ru.deltadelete.fastikvpn.data.settings

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import ru.deltadelete.fastikvpn.data.xray.Dns
import ru.deltadelete.fastikvpn.data.xray.XrayJson

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepositoryImpl(
    private val context: Context
) : SettingsRepository {

    override val themeFlow: Flow<AppTheme> = context.dataStore.data.map { preferences ->
        val themeString = preferences[THEME_KEY] ?: AppTheme.SYSTEM.name
        try {
            AppTheme.valueOf(themeString)
        } catch (e: IllegalArgumentException) {
            Log.e(
                TAG,
                "Failed to parse value from settings key `app_theme` as ${AppTheme::class.qualifiedName}",
                e
            )
            AppTheme.SYSTEM
        }
    }

    override val currentRoutingProfileId: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[ROUTING_PROFILE_KEY] ?: 0
    }

    override val currentConnectionId: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[CONNECTION_KEY] ?: 0
    }

    override val dns: Flow<Dns> = context.dataStore.data.map { preferences ->
        val rawJson = preferences[DNS_KEY] ?: "{}"
        try {
            XrayJson.decodeFromString(rawJson)
        } catch (e: SerializationException) {
            Log.e(
                TAG,
                "Failed to deserialize value from settings key `dns` as ${Dns::class.qualifiedName}",
                e
            )
            Dns()
        } catch (e: IllegalArgumentException) {
            Log.e(
                TAG,
                "Deserialized value is not a valid instance of ${Dns::class.qualifiedName}",
                e
            )
            Dns()
        }
    }

    override val accountToken: Flow<String?> =
        context.dataStore.data.map { preferences -> preferences[ACCOUNT_TOKEN_KEY] }

    override val warp: Flow<WarpSettings> =
        context.dataStore.data.map { preferences -> preferences[WARP_KEY].toWarpSettings() }

    override suspend fun saveTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[THEME_KEY] = theme.name
        }
    }

    override suspend fun saveCurrentRoutingProfileId(id: Int) {
        context.dataStore.edit { preferences ->
            preferences[ROUTING_PROFILE_KEY] = id
        }
    }

    override suspend fun updateDns(block: (Dns) -> Dns) {
        context.dataStore.edit { preferences ->
            val currentDns = preferences[DNS_KEY]?.let { rawJson ->
                try {
                    XrayJson.decodeFromString<Dns>(rawJson)
                } catch (e: SerializationException) {
                    Log.e(
                        TAG,
                        "Failed to deserialize value from settings key `dns` as ${Dns::class.qualifiedName}",
                        e
                    )
                    Dns()
                } catch (e: IllegalArgumentException) {
                    Log.e(
                        TAG,
                        "Deserialized value is not a valid instance of ${Dns::class.qualifiedName}",
                        e
                    )
                    Dns()
                }
            } ?: Dns()

            val updatedDns = block(currentDns)
            preferences[DNS_KEY] = XrayJson.encodeToString(updatedDns)
        }
    }

    override suspend fun saveCurrentConnectionId(id: Int) {
        context.dataStore.edit { preferences -> preferences[CONNECTION_KEY] = id }
    }

    override suspend fun saveAccountToken(token: String?) {
        context.dataStore.edit { preferences ->
            if (token == null) preferences.remove(ACCOUNT_TOKEN_KEY)
            else preferences[ACCOUNT_TOKEN_KEY] = token
        }
    }

    override suspend fun updateWarp(block: (WarpSettings) -> WarpSettings) {
        context.dataStore.edit { preferences ->
            val updated = block(preferences[WARP_KEY].toWarpSettings())
            preferences[WARP_KEY] = XrayJson.encodeToString(updated)
        }
    }

    private fun String?.toWarpSettings(): WarpSettings {
        if (this == null) return WarpSettings()
        return try {
            XrayJson.decodeFromString<WarpSettings>(this)
        } catch (e: SerializationException) {
            Log.e(TAG, "Failed to deserialize settings key `warp`", e)
            WarpSettings()
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Deserialized value is not a valid ${WarpSettings::class.qualifiedName}", e)
            WarpSettings()
        }
    }

    companion object {
        private const val TAG = "Fastik.Settings"
        private val THEME_KEY = stringPreferencesKey("app_theme")
        private val ROUTING_PROFILE_KEY = intPreferencesKey("current_routing_profile_id")
        private val CONNECTION_KEY = intPreferencesKey("current_connection_id")
        private val DNS_KEY = stringPreferencesKey("dns")
        private val ACCOUNT_TOKEN_KEY = stringPreferencesKey("account_token")
        private val WARP_KEY = stringPreferencesKey("warp")
    }
}