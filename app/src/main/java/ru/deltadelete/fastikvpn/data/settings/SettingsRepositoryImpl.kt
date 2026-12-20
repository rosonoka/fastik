package ru.deltadelete.fastikvpn.data.settings

import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import ru.deltadelete.fastikvpn.data.theme.ThemeRepository

private val Context.dataStore by preferencesDataStore(name = "settings")

class SettingsRepositoryImpl(
    private val context: Context
) : SettingsRepository {
    private val themeKey = stringPreferencesKey("app_theme")
    private val routingProfileKey = intPreferencesKey("current_routing_profile_id")

    override val themeFlow: Flow<AppTheme> = context.dataStore.data.map { preferences ->
        val themeString = preferences[themeKey] ?: AppTheme.SYSTEM.name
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
        preferences[routingProfileKey] ?: 0
    }

    override suspend fun saveTheme(theme: AppTheme) {
        context.dataStore.edit { preferences ->
            preferences[themeKey] = theme.name
        }
    }

    override suspend fun saveCurrentRoutingProfileId(id: Int) {
        context.dataStore.edit { preferences ->
            preferences[routingProfileKey] = id
        }
    }

    companion object {
        private const val TAG = "Fastik.Settings"
    }
}