@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package ru.deltadelete.fastikvpn.ui.pages

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Dns as DnsIcon
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.ui.navigation.LocalAppBarState
import ru.deltadelete.fastikvpn.ui.pages.routing.isIpv4
import ru.deltadelete.fastikvpn.ui.pages.routing.isIpv6
import ru.deltadelete.fastikvpn.viewmodel.pages.DnsSettingsViewModel
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.net.URI

/** Значение dialogTarget для добавления нового сервера. */
private const val NEW_SERVER = -1

@Composable
fun DnsSettingsPage(
    viewModel: DnsSettingsViewModel = hiltViewModel(),
) {
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val appBarState = LocalAppBarState.current

    // when (dialogTarget) {
    //      null -> диалога нет
    //      NEW_SERVER -> добавление
    //      >= 0 -> редактирование по индексу
    // }
    var dialogTarget by rememberSaveable { mutableStateOf<Int?>(null) }
    var showReset by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(appBarState) {
        appBarState.fab = {
            FloatingActionButton(onClick = { dialogTarget = NEW_SERVER }) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.dns_add_title)
                )
            }
        }
        appBarState.actions = {
            IconButton(onClick = { showReset = true }) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = stringResource(R.string.dns_reset)
                )
            }
        }
        onDispose {
            appBarState.fab = {}
            appBarState.actions = {}
        }
    }

    val list = servers

    dialogTarget?.let { target ->
        if (list != null) {
            val editing = list.getOrNull(target)
            DnsServerDialog(
                initial = editing.orEmpty(),
                existing = list,
                editing = editing,
                onDismiss = { dialogTarget = null },
                onConfirm = { value ->
                    if (editing == null) viewModel.addServer(value)
                    else viewModel.replaceServer(editing, value)
                    dialogTarget = null
                }
            )
        }
    }

    if (showReset) {
        AlertDialog(
            onDismissRequest = { showReset = false },
            icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null) },
            title = { Text(stringResource(R.string.dns_reset_title)) },
            text = { Text(stringResource(R.string.dns_reset_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.reset()
                    showReset = false
                }) { Text(stringResource(R.string.dns_reset_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showReset = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (list == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingIndicator()
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.dns_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        DnsServerList(
            servers = list,
            onEdit = { index -> dialogTarget = index },
            onDelete = viewModel::deleteServer,
            onReorder = viewModel::setServers,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DnsServerList(
    servers: List<String>,
    onEdit: (Int) -> Unit,
    onDelete: (String) -> Unit,
    onReorder: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var ordered by remember(servers) { mutableStateOf(servers) }
    val haptic = LocalHapticFeedback.current
    val lazyListState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(lazyListState) { from, to ->
        ordered = ordered.toMutableList().apply { add(to.index, removeAt(from.index)) }
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    LazyColumn(
        state = lazyListState,
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 88.dp),
    ) {
        // Адреса уникальны и проверяются при вводе, поэтому годятся как ключи
        itemsIndexed(ordered, key = { _, server -> server }) { index, server ->
            ReorderableItem(reorderState, key = server) { isDragging ->
                DnsServerCard(
                    server = server,
                    isDragging = isDragging,
                    canDelete = ordered.size > 1,
                    shapes = ListItemDefaults.segmentedShapes(index, ordered.size),
                    dragHandle = Modifier.draggableHandle(
                        onDragStarted = {
                            haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        },
                        onDragStopped = {
                            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            if (ordered != servers) onReorder(ordered)
                        },
                    ),
                    // индекс в исходном списке совпадает с индексом в ordered вне перетаскивания
                    onClick = { onEdit(ordered.indexOf(server)) },
                    onDelete = { onDelete(server) },
                )
            }
        }
    }
}

@Composable
private fun DnsServerCard(
    server: String,
    isDragging: Boolean,
    canDelete: Boolean,
    shapes: ListItemShapes,
    dragHandle: Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "dnsDragScale"
    )
    val kind = DnsServerKind.of(server)

    SegmentedListItem(
        onClick = onClick,
        selected = false,
        shapes = if (isDragging) ListItemDefaults.shapes(shape = RoundedCornerShape(28.dp)) else shapes,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        colors = ListItemDefaults.segmentedColors(
            containerColor = if (isDragging) scheme.surfaceContainerHighest else scheme.surfaceContainerLow
        ),
        leadingContent = {
            Surface(
                shape = MaterialShapes.Cookie6Sided.toShape(),
                color = scheme.secondaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.DnsIcon,
                        contentDescription = null,
                        tint = scheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDelete, enabled = canDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.dns_delete),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(modifier = dragHandle.size(48.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.DragHandle,
                        contentDescription = stringResource(R.string.rule_drag_handle),
                        tint = scheme.onSurfaceVariant
                    )
                }
            }
        }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = server,
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (kind != null) {
                Text(
                    text = stringResource(kind.label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DnsServerDialog(
    initial: String,
    existing: List<String>,
    editing: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initial) }
    val value = text.trim()
    @StringRes val error: Int? = validateDnsServer(value, existing, editing)
    val showError = value.isNotEmpty() && error != null
    val focusRequester = remember { FocusRequester() }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.DnsIcon, contentDescription = null) },
        title = {
            Text(
                stringResource(
                    if (editing == null) R.string.dns_add_title else R.string.dns_edit_title
                )
            )
        },
        text = {
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    label = { Text(stringResource(R.string.dns_field_label)) },
                    isError = showError,
                    supportingText = {
                        Text(
                            if (showError) stringResource(error!!)
                            else stringResource(R.string.dns_field_hint)
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
                Text(
                    text = stringResource(R.string.dns_presets),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DnsPresets.forEach { preset ->
                        SuggestionChip(
                            onClick = { text = preset.address },
                            label = { Text(preset.name) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(value) }, enabled = error == null) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

// модель и валидация

data class DnsPreset(val name: String, val address: String)

val DnsPresets = listOf(
    DnsPreset("Cloudflare", "1.1.1.1"),
    DnsPreset("Cloudflare DoH", "https+local://1.1.1.1/dns-query"),
    DnsPreset("Google", "8.8.8.8"),
    DnsPreset("Google DoH", "https+local://8.8.8.8/dns-query"),
    DnsPreset("Quad9", "9.9.9.9"),
    DnsPreset("AdGuard", "94.140.14.14"),
)

/**
 * Типы адресов DNS-сервера в Xray. Суффикс "+local" означает, что запрос к DNS
 * уходит напрямую, минуя маршрутизацию (а значит, и прокси).
 */
enum class DnsServerKind(val scheme: String?, @StringRes val label: Int) {
    Plain(null, R.string.dns_kind_plain),
    System("localhost", R.string.dns_kind_system),
    Doh("https", R.string.dns_kind_doh),
    DohLocal("https+local", R.string.dns_kind_doh_local),
    Tcp("tcp", R.string.dns_kind_tcp),
    TcpLocal("tcp+local", R.string.dns_kind_tcp_local),
    QuicLocal("quic+local", R.string.dns_kind_quic_local);

    companion object {
        /** null, если строка не похожа на допустимый адрес DNS-сервера. */
        fun of(server: String): DnsServerKind? {
            if (server.isEmpty() || server.any(Char::isWhitespace)) return null
            if (server == "localhost") return System
            if (isIpv4(server) || isIpv6(server)) return Plain

            val scheme = server.substringBefore("://", missingDelimiterValue = "")
            val kind = entries.firstOrNull { it.scheme != null && it.scheme == scheme && scheme != "localhost" }
                ?: return null
            // URI не делает сетевых запросов, только разбирает строку
            val host = runCatching { URI(server).host }.getOrNull()
            return if (host.isNullOrEmpty()) null else kind
        }
    }
}

@StringRes
internal fun validateDnsServer(value: String, existing: List<String>, editing: String?): Int? {
    if (value.isEmpty()) return R.string.dns_error_empty
    if (DnsServerKind.of(value) == null) return R.string.dns_error_format
    val duplicate = existing.any { it.equals(value, ignoreCase = true) && !it.equals(editing, ignoreCase = true) }
    return if (duplicate) R.string.dns_error_duplicate else null
}

