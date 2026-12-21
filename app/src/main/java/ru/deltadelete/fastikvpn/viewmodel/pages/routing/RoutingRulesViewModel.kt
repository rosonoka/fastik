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
import ru.deltadelete.fastikvpn.data.xray.Rule
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class RoutingRulesViewModel @Inject constructor(
    private val dao: RoutingProfileDao,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val profileId: Int = savedStateHandle["profile_id"]!!

    /** null - профиль ещё грузится или удален */
    val rules: StateFlow<List<Rule>?> = dao.getById(profileId)
        .map { it?.profile?.rules }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch { ensureRuleIds() }
    }

    private suspend fun ensureRuleIds() {
        val current = dao.getOnce(profileId) ?: return
        if (current.profile.rules.none { it.ruleTag == null }) return
        dao.modify(profileId) { p ->
            p.copy(
                profile = p.profile.copy(
                    rules = p.profile.rules.map {
                        if (it.ruleTag == null) it.copy(ruleTag = UUID.randomUUID().toString()) else it
                    }
                )
            )
        }
    }

    fun setRules(newRules: List<Rule>) {
        viewModelScope.launch {
            dao.modify(profileId) { it.copy(profile = it.profile.copy(rules = newRules)) }
        }
    }

    fun deleteRule(ruleId: String) {
        viewModelScope.launch {
            dao.modify(profileId) { p ->
                p.copy(profile = p.profile.copy(rules = p.profile.rules.filterNot { it.ruleTag == ruleId }))
            }
        }
    }
}