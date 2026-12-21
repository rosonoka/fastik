package ru.deltadelete.fastikvpn.viewmodel.pages.routing

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.data.xray.Rule
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.ui.pages.routing.RuleDraft
import java.util.UUID
import javax.inject.Inject
import kotlin.collections.plus

@HiltViewModel
class RoutingRuleEditViewModel @Inject constructor(
    private val dao: RoutingProfileDao,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val profileId: Int = savedStateHandle["profile_id"]!!

    /** null - создаем новое правило */
    private val ruleId: String? = savedStateHandle["rule_id"]

    /** null - правило еще загружается */
    var draft by mutableStateOf<RuleDraft?>(if (ruleId == null) RuleDraft() else null)
        private set

    var missing by mutableStateOf(false)
        private set

    var showErrors by mutableStateOf(false)
        private set

    private var saving = false

    init {
        if (ruleId != null) {
            viewModelScope.launch {
                val rule = dao.getOnce(profileId)?.profile?.rules?.firstOrNull { it.ruleTag == ruleId }
                if (rule == null) missing = true else draft = RuleDraft.from(rule)
            }
        }
    }

    fun update(block: RuleDraft.() -> RuleDraft) {
        draft = draft?.block()
    }

    fun save(onDone: () -> Unit) {
        val current = draft ?: return
        showErrors = true
        if (current.validate().hasErrors || saving) return
        saving = true

        viewModelScope.launch {
            dao.modify(profileId) { profile ->
                val rules = profile.profile.rules
                val updated = if (ruleId == null) {
                    rules + current.toRule(Rule(ruleTag = UUID.randomUUID().toString()))
                } else {
                    rules.map { if (it.ruleTag == ruleId) current.toRule(it) else it }
                }
                profile.copy(profile = profile.profile.copy(rules = updated))
            }
            onDone()
        }
    }
}