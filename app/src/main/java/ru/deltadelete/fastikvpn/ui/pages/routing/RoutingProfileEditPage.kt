@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package ru.deltadelete.fastikvpn.ui.pages.routing

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.navigate
import dev.olshevski.navigation.reimagined.pop
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.xray.DomainStrategy
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.ui.component.LinkItem
import ru.deltadelete.fastikvpn.ui.component.SingleChoiceDialog
import ru.deltadelete.fastikvpn.ui.component.SingleTextInputDialog
import ru.deltadelete.fastikvpn.ui.component.settingsGroup
import ru.deltadelete.fastikvpn.ui.pages.SettingsSubDestination
import javax.inject.Inject

@Composable
fun RoutingProfileEditPage(
    navController: NavController<AppDestination>,
    viewModel: RoutingProfileEditViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    when (val current = state) {
        RoutingProfileEditUiState.Loading -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            LoadingIndicator()
        }

        RoutingProfileEditUiState.NotFound -> LaunchedEffect(Unit) { navController.pop() }

        is RoutingProfileEditUiState.Ready -> RoutingProfileEditContent(
            state = current,
            onNameChange = viewModel::updateName,
            onDomainStrategyChange = viewModel::updateDomainStrategy,
            onOpenRules = {
                navController.navigate(SettingsSubDestination.RoutingRules(viewModel.profileId))
            }
        )
    }
}

@Composable
private fun RoutingProfileEditContent(
    state: RoutingProfileEditUiState.Ready,
    onNameChange: (String) -> Unit,
    onDomainStrategyChange: (DomainStrategy) -> Unit,
    onOpenRules: () -> Unit,
) {
    val mainSettingsTitle = stringResource(R.string.settings_group_routing_profile_main)
    val rulesTitle = stringResource(R.string.title_routing_rules_page)

    var showNameEditDialog by rememberSaveable { mutableStateOf(false) }
    var showSelectDomainStrategy by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top),
        horizontalAlignment = Alignment.Start,
        modifier = Modifier.fillMaxSize(),
    ) {
        settingsGroup(mainSettingsTitle) {
            LinkItem(
                title = stringResource(R.string.field_name_routing_profile_name),
                subtitle = state.name,
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Label,
                        contentDescription = null
                    )
                }
            ) {
                showNameEditDialog = true
            }

            LinkItem(
                title = stringResource(R.string.field_name_routing_profile_strategy),
                subtitle = stringResource(state.domainStrategy.toTranslationKey()),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null
                    )
                }
            ) {
                showSelectDomainStrategy = true
            }
        }

        settingsGroup(rulesTitle) {
            LinkItem(
                title = rulesTitle,
                subtitle = pluralStringResource(
                    R.plurals.routing_profile_rules_count,
                    state.rulesCount,
                    state.rulesCount
                ),
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.AltRoute,
                        contentDescription = null
                    )
                },
            ) {
                onOpenRules()
            }
        }
    }

    SingleTextInputDialog(
        shown = showNameEditDialog,
        value = state.name,
        onDismiss = { showNameEditDialog = false },
        onConfirm = { newName ->
            if (newName.isBlank()) {
                false
            } else {
                onNameChange(newName)
                true
            }
        }
    )

    SingleChoiceDialog(
        shown = showSelectDomainStrategy,
        selectedValue = state.domainStrategy,
        items = DomainStrategy.entries,
        label = { Text(stringResource(it.toTranslationKey())) },
        onDismiss = { showSelectDomainStrategy = false },
        onConfirm = {
            onDomainStrategyChange(it)
            true
        }
    )
}

@StringRes
fun DomainStrategy.toTranslationKey(): Int = when (this) {
    DomainStrategy.AsIs -> R.string.domain_strategy_as_is
    DomainStrategy.IPOnDemand -> R.string.domain_strategy_ip_on_demand
    DomainStrategy.IPIfNonMatch -> R.string.domain_strategy_ip_if_non_match
}

sealed interface RoutingProfileEditUiState {
    data object Loading : RoutingProfileEditUiState
    data object NotFound : RoutingProfileEditUiState
    data class Ready(
        val name: String,
        val domainStrategy: DomainStrategy,
        val rulesCount: Int,
    ) : RoutingProfileEditUiState
}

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