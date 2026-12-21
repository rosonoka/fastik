package ru.deltadelete.fastikvpn.data.settings

import kotlinx.coroutines.flow.Flow
import ru.deltadelete.fastikvpn.data.xray.Dns

interface SettingsRepository {
    val themeFlow: Flow<AppTheme>
    val currentRoutingProfileId: Flow<Int>
    val dns: Flow<Dns>

    suspend fun saveTheme(theme: AppTheme)
    suspend fun saveCurrentRoutingProfileId(id: Int)
    suspend fun updateDns(block: (Dns) -> Dns)
}