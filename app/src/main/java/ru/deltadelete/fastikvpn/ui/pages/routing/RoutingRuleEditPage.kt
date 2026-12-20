@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)

package ru.deltadelete.fastikvpn.ui.pages.routing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.pop
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.xray.Rule
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.ui.navigation.LocalAppBarState
import java.util.UUID
import javax.inject.Inject

@Composable
fun RoutingRuleEditPage(
    navController: NavController<AppDestination>,
    viewModel: RoutingRuleEditViewModel = hiltViewModel(),
) {
    val appBarState = LocalAppBarState.current

    DisposableEffect(appBarState) {
        appBarState.fab = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.save { navController.pop() } },
                icon = { Icon(imageVector = Icons.Rounded.Check, contentDescription = null) },
                text = { Text(stringResource(R.string.rule_save)) },
            )
        }
        onDispose { appBarState.fab = {} }
    }

    if (viewModel.missing) {
        // Правило удалили, пока экран был открыт
        LaunchedEffect(Unit) { navController.pop() }
        return
    }

    val draft = viewModel.draft
    if (draft == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingIndicator()
        }
        return
    }

    val errors = remember(draft) { draft.validate() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // Действие
        Section(stringResource(R.string.rule_section_action)) {
            ConnectedChoiceRow(
                options = RuleAction.entries,
                selected = draft.action,
                onSelect = { picked -> viewModel.update { copy(action = picked) } },
            ) { action ->
                Icon(
                    imageVector = action.icon,
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize)
                )
                Spacer(Modifier.size(ButtonDefaults.IconSpacing))
                Text(
                    text = stringResource(action.label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Условия
        Section(stringResource(R.string.rule_section_conditions)) {
            Text(
                text = stringResource(R.string.rule_conditions_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (viewModel.showErrors && errors.noConditions) {
                Text(
                    text = stringResource(R.string.rule_error_no_conditions),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            RuleTextField(
                value = draft.domains,
                onValueChange = { viewModel.update { copy(domains = it) } },
                label = stringResource(R.string.rule_section_domains),
                hint = stringResource(R.string.rule_domains_hint),
                error = errors.domains,
                minLines = 3,
            )
            RuleTextField(
                value = draft.ips,
                onValueChange = { viewModel.update { copy(ips = it) } },
                label = stringResource(R.string.rule_section_ips),
                hint = stringResource(R.string.rule_ips_hint),
                error = errors.ips,
                minLines = 3,
            )
            RuleTextField(
                value = draft.port,
                onValueChange = { viewModel.update { copy(port = it) } },
                label = stringResource(R.string.rule_section_port),
                hint = stringResource(R.string.rule_port_hint),
                error = errors.port,
                singleLine = true,
                keyboardType = KeyboardType.Ascii,
            )
        }

        // Сеть
        Section(stringResource(R.string.rule_section_network)) {
            ConnectedChoiceRow(
                options = RuleNetwork.entries,
                selected = draft.network,
                onSelect = { picked -> viewModel.update { copy(network = picked) } },
            ) { network ->
                Text(text = stringResource(network.label), maxLines = 1)
            }
        }

        // Протоколы (sniffing), множественный выбор
        Section(stringResource(R.string.rule_section_protocols)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RuleProtocolOptions.forEach { option ->
                    ToggleButton(
                        checked = option.tag in draft.protocols,
                        onCheckedChange = { isChecked ->
                            viewModel.update {
                                copy(
                                    protocols = if (isChecked) protocols + option.tag
                                    else protocols - option.tag
                                )
                            }
                        },
                    ) {
                        Text(option.label)
                    }
                }
            }
            Text(
                text = stringResource(R.string.rule_protocols_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.primary
        )
        content()
    }
}

@Composable
private fun <T> ConnectedChoiceRow(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = option == selected,
                onCheckedChange = { onSelect(option) },
                shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
                modifier = Modifier
                    .weight(1f)
                    .semantics { role = Role.RadioButton },
            ) {
                content(option)
            }
        }
    }
}

@Composable
private fun RuleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
    error: FieldError?,
    modifier: Modifier = Modifier,
    minLines: Int = 1,
    singleLine: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Uri,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = { Text(error?.asText() ?: hint) },
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = keyboardType,
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun FieldError.asText(): String =
    if (arg == null) stringResource(res) else stringResource(res, arg)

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