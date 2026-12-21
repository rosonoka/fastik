package ru.deltadelete.fastikvpn.viewmodel.pages.routing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.data.settings.SettingsRepository
import ru.deltadelete.fastikvpn.data.xray.Routing
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.database.entity.RoutingProfile
import javax.inject.Inject

@HiltViewModel
class RoutingProfilesViewModel @Inject constructor(
    private val dao: RoutingProfileDao,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    val profiles: StateFlow<List<RoutingProfile>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val currentProfile: StateFlow<Int> = settingsRepository.currentRoutingProfileId.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    fun newProfile(name: String) {
        viewModelScope.launch {
            dao.upsert(RoutingProfile(name = name, profile = Routing()))
        }
    }

    fun selectProfile(id: Int) {
        viewModelScope.launch {
            settingsRepository.saveCurrentRoutingProfileId(id)
        }
    }

    fun deleteProfile(id: Int) {
        viewModelScope.launch {
            dao.deleteById(id)
        }
    }
}