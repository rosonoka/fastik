@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package ru.deltadelete.fastikvpn.ui.pages.connections

import android.text.format.DateUtils
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults.animateIcon
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.navigate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.settings.SettingsRepository
import ru.deltadelete.fastikvpn.data.subscription.ImportInput
import ru.deltadelete.fastikvpn.data.subscription.SubscriptionRepository
import ru.deltadelete.fastikvpn.data.subscription.classifyImport
import ru.deltadelete.fastikvpn.data.xray.Outbound
import ru.deltadelete.fastikvpn.database.dao.ConnectionDao
import ru.deltadelete.fastikvpn.database.dao.SubscriptionDao
import ru.deltadelete.fastikvpn.database.entity.Connection
import ru.deltadelete.fastikvpn.database.entity.Subscription
import ru.deltadelete.fastikvpn.network.SubscriptionException
import ru.deltadelete.fastikvpn.ui.navigation.LocalAppBarState
import javax.inject.Inject

/** Ключ группы "добавлено вручную" (у подписок ключем является их id). */
internal const val MANUAL_GROUP = -1

@Composable
fun ConnectionsPage(
    navController: NavController<AppDestination>,
    viewModel: ConnectionsViewModel = hiltViewModel(),
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val selectedId by viewModel.selectedId.collectAsStateWithLifecycle()
    val collapsed by viewModel.collapsed.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()

    val appBarState = LocalAppBarState.current
    val resources = LocalResources.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var menuExpanded by rememberSaveable { mutableStateOf(false) }
    var showImport by rememberSaveable { mutableStateOf(false) }
    var importInitialText by rememberSaveable { mutableStateOf("") }
    var connectionToDelete by remember { mutableStateOf<Connection?>(null) }
    var subscriptionToDelete by remember { mutableStateOf<Subscription?>(null) }

    BackHandler(enabled = menuExpanded) { menuExpanded = false }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(
                resources.getString(message.res, *message.args.toTypedArray())
            )
        }
    }

    DisposableEffect(appBarState) {
        appBarState.actions = {
            IconButton(onClick = viewModel::refreshAll) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.sub_refresh_all)
                )
            }
        }
        onDispose { appBarState.actions = {} }
    }

    if (showImport) {
        ImportDialog(
            initialText = importInitialText,
            state = importState,
            onEdited = viewModel::resetImport,
            onDismiss = {
                viewModel.resetImport()
                showImport = false
            },
            onConfirm = { text, name ->
                viewModel.submitImport(text, name) { showImport = false }
            }
        )
    }

    connectionToDelete?.let { connection ->
        ConfirmDialog(
            title = stringResource(R.string.connection_delete_title),
            message = stringResource(R.string.connection_delete_message, connection.name),
            onConfirm = {
                viewModel.deleteConnection(connection.id)
                connectionToDelete = null
            },
            onDismiss = { connectionToDelete = null }
        )
    }

    subscriptionToDelete?.let { subscription ->
        ConfirmDialog(
            title = stringResource(R.string.subscription_delete_title),
            message = stringResource(R.string.subscription_delete_message, subscription.name),
            onConfirm = {
                viewModel.deleteSubscription(subscription.id)
                subscriptionToDelete = null
            },
            onDismiss = { subscriptionToDelete = null }
        )
    }

    val list = groups
    Box(Modifier.fillMaxSize()) {
        when {
            list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                LoadingIndicator()
            }

            list.isEmpty() -> EmptyConnections()

            else -> ConnectionsList(
                groups = list,
                selectedId = selectedId,
                collapsed = collapsed,
                refreshing = refreshing,
                onToggleGroup = viewModel::toggleGroup,
                onRefresh = viewModel::refresh,
                onDeleteSubscription = { subscriptionToDelete = it },
                onSelect = viewModel::select,
                onDeleteConnection = { connectionToDelete = it },
                onEditConnection = {
                    navController.navigate(
                        ConnectionsSubDestination.ConnectionEdit(
                            it
                        )
                    )
                },
            )
        }

        // Затемнение, пока открыто меню FAB; тап вне меню закрывает его
        AnimatedVisibility(visible = menuExpanded, enter = fadeIn(), exit = fadeOut()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { menuExpanded = false }
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 88.dp, bottom = 16.dp)
        )

        val toggleDescription = stringResource(R.string.connections_menu_toggle)
        FloatingActionButtonMenu(
            modifier = Modifier.align(Alignment.BottomEnd),
            expanded = menuExpanded,
            button = {
                ToggleFloatingActionButton(
                    modifier = Modifier.semantics { contentDescription = toggleDescription },
                    checked = menuExpanded,
                    onCheckedChange = { menuExpanded = it },
                ) {
                    val icon by remember {
                        derivedStateOf {
                            if (checkedProgress > 0.5f) Icons.Rounded.Close else Icons.Rounded.Add
                        }
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.animateIcon({ checkedProgress })
                    )
                }
            }
        ) {
            FloatingActionButtonMenuItem(
                onClick = {
                    menuExpanded = false
                    navController.navigate(ConnectionsSubDestination.Account)
                },
                icon = { Icon(Icons.Rounded.AccountCircle, contentDescription = null) },
                text = { Text(stringResource(R.string.connections_add_account)) },
            )
            FloatingActionButtonMenuItem(
                onClick = {
                    menuExpanded = false
                    navController.navigate(ConnectionsSubDestination.ConnectionEdit(null))
                },
                icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                text = { Text(stringResource(R.string.connections_add_manual)) },
            )
            FloatingActionButtonMenuItem(
                onClick = {
                    menuExpanded = false
                    scope.launch {
                        val text = clipboard.getClipEntry()
                            ?.clipData
                            ?.takeIf { it.itemCount > 0 }
                            ?.getItemAt(0)
                            ?.text
                            ?.toString()
                            .orEmpty()
                        importInitialText = text.trim()
                        viewModel.resetImport()
                        showImport = true
                    }
                },
                icon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null) },
                text = { Text(stringResource(R.string.connections_add_clipboard)) },
            )
            FloatingActionButtonMenuItem(
                onClick = {
                    menuExpanded = false
                    navController.navigate(ConnectionsSubDestination.QrImport)
                },
                icon = { Icon(Icons.Rounded.QrCodeScanner, contentDescription = null) },
                text = { Text(stringResource(R.string.connections_add_qr)) },
            )

        }
    }
}

@Composable
private fun ConnectionsList(
    groups: List<ConnectionGroup>,
    selectedId: Int,
    collapsed: Set<Int>,
    refreshing: Set<Int>,
    onToggleGroup: (Int) -> Unit,
    onRefresh: (Int) -> Unit,
    onDeleteSubscription: (Subscription) -> Unit,
    onSelect: (Int) -> Unit,
    onDeleteConnection: (Connection) -> Unit,
    onEditConnection: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
    ) {
        groups.forEach { group ->
            val isCollapsed = group.key in collapsed
            val subscription = group.subscription

            item(key = "group-${group.key}") {
                GroupHeader(
                    title = subscription?.name ?: stringResource(R.string.connections_group_manual),
                    lines = subscription?.summaryLines(group.connections.size).orEmpty(),
                    collapsed = isCollapsed,
                    refreshing = subscription != null && subscription.id in refreshing,
                    onToggle = { onToggleGroup(group.key) },
                    onRefresh = subscription?.let { { onRefresh(it.id) } },
                    onDelete = subscription?.let { { onDeleteSubscription(it) } },
                    modifier = Modifier
                        .animateItem()
                        .padding(top = 12.dp)
                )
            }

            if (!isCollapsed) {
                if (group.connections.isEmpty()) {
                    item(key = "empty-${group.key}") {
                        Text(
                            text = stringResource(R.string.connections_group_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .animateItem()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
                itemsIndexed(
                    group.connections,
                    key = { _, c -> "conn-${c.id}" }) { index, connection ->
                    ConnectionCard(
                        connection = connection,
                        selected = connection.id == selectedId,
                        shapes = ListItemDefaults.segmentedShapes(index, group.connections.size),
                        onSelect = { onSelect(connection.id) },
                        onDelete = if (subscription == null) {
                            { onDeleteConnection(connection) }
                        } else null,
                        onEdit = if (subscription == null) {
                            { onEditConnection(connection.id) }
                        } else null,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(
    title: String,
    lines: List<String>,
    collapsed: Boolean,
    refreshing: Boolean,
    onToggle: () -> Unit,
    onRefresh: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = if (collapsed) -90f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "groupChevron"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .graphicsLayer { rotationZ = rotation }
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            lines.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onRefresh != null) {
            if (refreshing) {
                LoadingIndicator(Modifier
                    .padding(8.dp)
                    .size(32.dp))
            } else {
                IconButton(onClick = onRefresh) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.sub_refresh)
                    )
                }
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.sub_delete)
                )
            }
        }
    }
}

@Composable
private fun ConnectionCard(
    connection: Connection,
    selected: Boolean,
    shapes: ListItemShapes,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val iconCornerRadius by animateDpAsState(
        targetValue = if (selected) 24.dp else 16.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "connectionIconRadius"
    )

    SegmentedListItem(
        onClick = onSelect,
        selected = selected,
        modifier = modifier.fillMaxWidth(),
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = scheme.surfaceContainerLow,
            selectedContainerColor = scheme.secondaryContainer.copy(alpha = 0.45f)
        ),
        leadingContent = {
            Surface(
                shape = RoundedCornerShape(iconCornerRadius),
                color = if (selected) scheme.primary else scheme.secondaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.Check else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = if (selected) scheme.onPrimary else scheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onEdit != null) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = stringResource(R.string.connection_edit),
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.connection_delete),
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = connection.name,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = connection.details(),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyConnections() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = MaterialShapes.Cookie9Sided.toShape(),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(120.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Storage,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        Text(
            text = stringResource(R.string.connections_empty_title),
            style = MaterialTheme.typography.headlineSmallEmphasized
        )
        Text(
            text = stringResource(R.string.connections_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun ImportDialog(
    initialText: String,
    state: ImportState,
    onEdited: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (text: String, name: String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initialText) }
    var name by rememberSaveable { mutableStateOf("") }
    val input = remember(text) { classifyImport(text) }
    val loading = state is ImportState.Loading

    AlertDialog(
        onDismissRequest = { if (!loading) onDismiss() },
        icon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null) },
        title = { Text(stringResource(R.string.import_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        onEdited()
                    },
                    enabled = !loading,
                    minLines = 3,
                    maxLines = 6,
                    label = { Text(stringResource(R.string.import_field_label)) },
                    isError = state is ImportState.Error,
                    supportingText = {
                        if (state is ImportState.Error) {
                            Text(
                                stringResource(
                                    state.message.res,
                                    *state.message.args.toTypedArray()
                                )
                            )
                        } else {
                            Text(stringResource(R.string.import_field_hint))
                        }
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                // Имя нужно только подписке, у отдельных ссылок имя берется из их хештега после ссылки
                if (input is ImportInput.SubscriptionUrl) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        enabled = !loading,
                        singleLine = true,
                        label = { Text(stringResource(R.string.import_name_label)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text, name) },
                enabled = input !is ImportInput.Invalid && !loading
            ) { Text(stringResource(R.string.import_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !loading) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
private fun ConfirmDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.connections_delete_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

// форматирование

@Composable
private fun Connection.details(): String {
    val protocol = when (outbound) {
        is Outbound.Vless -> "VLESS"
        is Outbound.Masque -> "MASQUE"
        Outbound.Direct -> "Direct"
        Outbound.Block -> "Block"
    }
    return if (host != null && port != null) "$protocol · ${hostPort(host, port)}" else protocol
}

private fun hostPort(host: String, port: Int): String =
    if (':' in host) "[$host]:$port" else "$host:$port"

@Composable
private fun Subscription.summaryLines(count: Int): List<String> {
    val context = LocalContext.current
    val lines = mutableListOf<String>()

    val counter = pluralStringResource(R.plurals.connections_count, count, count)
    val updated = updatedAt?.let {
        DateUtils.getRelativeTimeSpanString(
            it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS
        ).toString()
    }
    lines += "$counter · " + if (updated != null) {
        stringResource(R.string.sub_updated_at, updated)
    } else {
        stringResource(R.string.sub_never_updated)
    }

    val expires = expireAt?.let {
        stringResource(
            R.string.sub_expires,
            DateUtils.formatDateTime(
                context, it, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR
            )
        )
    }
    if (totalBytes != null) {
        val traffic = stringResource(
            R.string.sub_traffic,
            Formatter.formatShortFileSize(context, usedBytes ?: 0L),
            Formatter.formatShortFileSize(context, totalBytes)
        )
        lines += if (expires != null) "$traffic · $expires" else traffic
    } else if (expires != null) {
        lines += expires
    }
    return lines
}

// состояние

data class UiMessage(@StringRes val res: Int, val args: List<Any> = emptyList())

sealed interface ImportState {
    data object Idle : ImportState
    data object Loading : ImportState
    data class Error(val message: UiMessage) : ImportState
}

data class ConnectionGroup(
    /** null - группа "добавлено вручную". */
    val subscription: Subscription?,
    val connections: List<Connection>,
) {
    val key: Int get() = subscription?.id ?: MANUAL_GROUP
}

@HiltViewModel
class ConnectionsViewModel @Inject constructor(
    private val subscriptionDao: SubscriptionDao,
    private val connectionDao: ConnectionDao,
    private val subscriptions: SubscriptionRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    /** null - данные еще грузятся. Сначала "вручную", потом подписки. */
    val groups: StateFlow<List<ConnectionGroup>?> =
        combine(subscriptionDao.getAll(), connectionDao.getAll()) { subs, connections ->
            val bySubscription = connections.groupBy { it.subscriptionId }
            buildList {
                bySubscription[null]?.let { add(ConnectionGroup(null, it)) }
                subs.forEach { add(ConnectionGroup(it, bySubscription[it.id].orEmpty())) }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedId: StateFlow<Int> = settings.currentConnectionId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _collapsed = MutableStateFlow(emptySet<Int>())
    val collapsed: StateFlow<Set<Int>> = _collapsed

    private val _refreshing = MutableStateFlow(emptySet<Int>())
    val refreshing: StateFlow<Set<Int>> = _refreshing

    private val _importState = MutableStateFlow<ImportState>(ImportState.Idle)
    val importState: StateFlow<ImportState> = _importState

    private val _events = Channel<UiMessage>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun toggleGroup(key: Int) {
        _collapsed.update { if (key in it) it - key else it + key }
    }

    fun select(connectionId: Int) {
        viewModelScope.launch { settings.saveCurrentConnectionId(connectionId) }
    }

    fun deleteConnection(id: Int) {
        viewModelScope.launch { connectionDao.deleteById(id) }
    }

    fun deleteSubscription(id: Int) {
        viewModelScope.launch { subscriptionDao.deleteById(id) }
    }

    fun resetImport() {
        if (_importState.value !is ImportState.Loading) _importState.value = ImportState.Idle
    }

    fun submitImport(text: String, name: String, onSuccess: () -> Unit) {
        if (_importState.value is ImportState.Loading) return
        _importState.value = ImportState.Loading

        viewModelScope.launch {
            try {
                val count = when (val input = classifyImport(text)) {
                    is ImportInput.SubscriptionUrl -> subscriptions.addSubscription(name, input.url)
                    is ImportInput.Links -> subscriptions.importLinks(input.links)
                    ImportInput.Invalid -> throw SubscriptionException(SubscriptionException.Kind.InvalidUrl)
                }
                _importState.value = ImportState.Idle
                _events.send(UiMessage(R.string.connections_added, listOf(count)))
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SubscriptionException) {
                _importState.value = ImportState.Error(e.toMessage())
            } catch (e: Exception) {
                _importState.value = ImportState.Error(UiMessage(R.string.sub_error_unknown))
            }
        }
    }

    fun refresh(id: Int) {
        if (id in _refreshing.value) return
        _refreshing.update { it + id }

        viewModelScope.launch {
            try {
                val count = subscriptions.refresh(id)
                _events.send(UiMessage(R.string.sub_updated, listOf(count)))
            } catch (e: CancellationException) {
                throw e
            } catch (e: SubscriptionException) {
                _events.send(e.toMessage())
            } catch (e: Exception) {
                _events.send(UiMessage(R.string.sub_error_unknown))
            } finally {
                _refreshing.update { it - id }
            }
        }
    }

    fun refreshAll() {
        groups.value?.mapNotNull { it.subscription?.id }?.forEach(::refresh)
    }

    private fun SubscriptionException.toMessage(): UiMessage = when (kind) {
        SubscriptionException.Kind.InvalidUrl -> UiMessage(R.string.sub_error_invalid_url)
        SubscriptionException.Kind.Duplicate -> UiMessage(R.string.sub_error_duplicate)
        SubscriptionException.Kind.Network -> UiMessage(R.string.sub_error_network)
        SubscriptionException.Kind.Http -> UiMessage(
            R.string.sub_error_http,
            listOf(detail.orEmpty())
        )

        SubscriptionException.Kind.TooLarge -> UiMessage(R.string.sub_error_too_large)
        SubscriptionException.Kind.Empty -> UiMessage(R.string.sub_error_empty)
    }
}