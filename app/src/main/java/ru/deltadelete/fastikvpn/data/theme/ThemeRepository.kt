package ru.deltadelete.fastikvpn.data.theme

import kotlinx.coroutines.flow.Flow
import ru.deltadelete.fastikvpn.data.settings.AppTheme
import ru.deltadelete.fastikvpn.data.settings.SettingsRepository

class ThemeRepository(
    private val base: SettingsRepository,
) {
    val themeFlow: Flow<AppTheme> = base.themeFlow

    suspend fun saveTheme(theme: AppTheme) {
        base.saveTheme(theme)
    }
}