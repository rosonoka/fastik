package ru.deltadelete.fastikvpn.viewmodel.pages

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.application
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.data.LocaleHelper
import ru.deltadelete.fastikvpn.data.settings.AppTheme
import ru.deltadelete.fastikvpn.data.theme.ThemeRepository
import ru.deltadelete.fastikvpn.ui.pages.Language
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val repository: ThemeRepository
) : AndroidViewModel(application) {
    val themeState: StateFlow<AppTheme> = repository.themeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppTheme.SYSTEM
    )

    val supportedLanguages = listOf(
        Language(null, "System"),
        Language("en", "English"),
        Language("ru", "Русский")
    )

    private val _selectedLanguage = MutableStateFlow(
        LocaleHelper.getCurrentLanguageTag(application)
    )

    val selectedLanguage: StateFlow<String?> = _selectedLanguage.asStateFlow()

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            repository.saveTheme(theme)
        }
    }

    fun setLanguage(tag: String?) {
        LocaleHelper.setAppLocale(application, tag)
        _selectedLanguage.value = tag
    }
}