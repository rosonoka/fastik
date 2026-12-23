package ru.deltadelete.fastikvpn.data.settings

import kotlinx.coroutines.flow.Flow
import ru.deltadelete.fastikvpn.data.xray.Dns

interface SettingsRepository {
    val themeFlow: Flow<AppTheme>
    val currentRoutingProfileId: Flow<Int>
    val currentConnectionId: Flow<Int>
    val dns: Flow<Dns>
    val accountToken: Flow<String?>
    val warp: Flow<WarpSettings>

    suspend fun saveTheme(theme: AppTheme)
    suspend fun saveCurrentRoutingProfileId(id: Int)
    suspend fun saveCurrentConnectionId(id: Int)
    suspend fun updateDns(block: (Dns) -> Dns)
    suspend fun saveAccountToken(token: String?)
    suspend fun updateWarp(block: (WarpSettings) -> WarpSettings)
}