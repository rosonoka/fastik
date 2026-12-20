package ru.deltadelete.fastikvpn.data.settings

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val themeFlow: Flow<AppTheme>
    val currentRoutingProfileId: Flow<Int>

    suspend fun saveTheme(theme: AppTheme)
    suspend fun saveCurrentRoutingProfileId(id: Int)
}