package ru.deltadelete.fastikvpn.viewmodel.pages.routing

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.data.xray.DomainStrategy
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.ui.pages.routing.RoutingProfileEditUiState
import javax.inject.Inject


@HiltViewModel
class RoutingProfileEditViewModel @Inject constructor(
    private val dao: RoutingProfileDao,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val profileId: Int = savedStateHandle["profile_id"]!!

    val state: StateFlow<RoutingProfileEditUiState> = dao.getById(profileId)
        .map { profile ->
            if (profile == null) {
                RoutingProfileEditUiState.NotFound
            } else {
                RoutingProfileEditUiState.Ready(
                    name = profile.name,
                    domainStrategy = profile.profile.domainStrategy,
                    rulesCount = profile.profile.rules.size,
                )
            }
        }
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = RoutingProfileEditUiState.Loading
        )

    fun updateName(newName: String) {
        viewModelScope.launch {
            dao.updateName(profileId, newName.trim())
        }
    }

    fun updateDomainStrategy(newDomainStrategy: DomainStrategy) {
        viewModelScope.launch {
            dao.modify(profileId) {
                it.copy(profile = it.profile.copy(domainStrategy = newDomainStrategy))
            }
        }
    }
}