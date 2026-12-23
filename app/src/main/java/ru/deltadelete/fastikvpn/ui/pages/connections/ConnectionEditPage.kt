@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package ru.deltadelete.fastikvpn.ui.pages.connections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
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
import ru.deltadelete.fastikvpn.database.dao.ConnectionDao
import ru.deltadelete.fastikvpn.database.entity.Connection
import ru.deltadelete.fastikvpn.ui.navigation.LocalAppBarState
import ru.deltadelete.fastikvpn.ui.pages.routing.FieldError
import javax.inject.Inject
import kotlin.collections.isNotEmpty

@Composable
fun ConnectionEditPage(
    navController: NavController<AppDestination>,
    viewModel: ConnectionEditViewModel = hiltViewModel(),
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
        // Подключение удалили, либо оно из подписки, а значит вручную не редактируем
        LaunchedEffect(Unit) { navController.pop() }
        return
    }

    if (viewModel.unsupported) {
        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.connection_unsupported),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    val spec = viewModel.spec
    val draft = viewModel.draft
    if (spec == null || draft == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }

    val errors: Map<String, FieldError> = remember(draft, viewModel.showErrors) {
        if (viewModel.showErrors) draft.validate() else emptyMap()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (viewModel.canChooseSpec) {
            DropdownField(
                label = stringResource(R.string.form_protocol),
                options = viewModel.specs,
                selected = spec,
                optionLabel = { stringResource(it.label) },
                onSelect = viewModel::selectSpec,
            )
        }
        spec.Fields(draft = draft, errors = errors, onChange = viewModel::update)
    }
}

@HiltViewModel
class ConnectionEditViewModel @Inject constructor(
    private val dao: ConnectionDao,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    /** = -1 - новое подключение */
    private val connectionId: Int = savedStateHandle["connection_id"] ?: -1

    val specs: List<ConnectionFormSpec> = ConnectionForms.all

    /** Выбор протокола имеет смысл только при создании и когда форм больше одной. */
    val canChooseSpec: Boolean get() = connectionId < 0 && specs.size > 1

    var spec by mutableStateOf<ConnectionFormSpec?>(null)
        private set

    var draft by mutableStateOf<ConnectionDraft?>(null)
        private set

    var missing by mutableStateOf(false)
        private set

    /** Подключение есть, но пока что не умеем его редактировать. */
    var unsupported by mutableStateOf(false)
        private set

    var showErrors by mutableStateOf(false)
        private set

    private var existing: Connection? = null
    private var saving = false

    init {
        if (connectionId < 0) {
            val first = specs.first()
            spec = first
            draft = first.newDraft()
        } else {
            viewModelScope.launch {
                val connection = dao.getOnce(connectionId)
                if (connection == null || connection.subscriptionId != null) {
                    missing = true
                    return@launch
                }
                for (candidate in specs) {
                    val restored = candidate.fromConnection(connection) ?: continue
                    existing = connection
                    spec = candidate
                    draft = restored
                    return@launch
                }
                unsupported = true
            }
        }
    }

    fun update(newDraft: ConnectionDraft) {
        draft = newDraft
    }

    fun selectSpec(newSpec: ConnectionFormSpec) {
        spec = newSpec
        draft = newSpec.newDraft()
        showErrors = false
    }

    /** Сохраняет подключение, вызывая [onDone] после записи в БД. */
    fun save(onDone: () -> Unit) {
        val current = draft ?: return
        showErrors = true
        if (current.validate().isNotEmpty() || saving) return
        saving = true

        viewModelScope.launch {
            val parsed = current.build()
            val old = existing
            if (old == null) {
                dao.addManual(
                    listOf(
                        Connection(
                            name = parsed.name,
                            host = parsed.host,
                            port = parsed.port,
                            outbound = parsed.outbound,
                        )
                    )
                )
            } else {
                dao.update(
                    old.copy(
                        name = parsed.name,
                        host = parsed.host,
                        port = parsed.port,
                        outbound = parsed.outbound,
                    )
                )
            }
            onDone()
        }
    }
}