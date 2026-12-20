@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package ru.deltadelete.fastikvpn.ui.pages.routing

import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.ApplicationInfo
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.navigate
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.xray.Rule
import ru.deltadelete.fastikvpn.data.xray.XrayJson
import ru.deltadelete.fastikvpn.database.dao.RoutingProfileDao
import ru.deltadelete.fastikvpn.ui.navigation.LocalAppBarState
import ru.deltadelete.fastikvpn.ui.pages.SettingsSubDestination
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import java.util.UUID
import javax.inject.Inject

@Composable
fun RoutingRulesPage(
    navController: NavController<AppDestination>,
    viewModel: RoutingRulesViewModel = hiltViewModel(),
) {
    val rules by viewModel.rules.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val currentRules by rememberUpdatedState(rules)
    val appBarState = LocalAppBarState.current
    var ruleToDelete by remember { mutableStateOf<Rule?>(null) }

    DisposableEffect(appBarState) {
        appBarState.fab = {
            FloatingActionButton(onClick = {
                navController.navigate(
                    SettingsSubDestination.RoutingRuleEdit(viewModel.profileId, ruleId = null)
                )
            }) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = stringResource(R.string.title_routing_rule_add_page)
                )
            }
        }
        onDispose { appBarState.fab = {} }
    }

    DisposableEffect(appBarState) {
        val isDebuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        if (!isDebuggable) return@DisposableEffect onDispose { }

        appBarState.actions = {
            IconButton(onClick = {
                val json = XrayJson.encodeToString(currentRules.orEmpty())
                Log.d("RoutingDump", json)
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("routing rules", json))
            }) {
                Icon(Icons.Rounded.BugReport, contentDescription = "Dump JSON")
            }
        }
        onDispose { appBarState.actions = {} }
    }

    ruleToDelete?.let { rule ->
        AlertDialog(
            onDismissRequest = { ruleToDelete = null },
            title = { Text(stringResource(R.string.rule_delete_title)) },
            text = { Text(stringResource(R.string.rule_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    rule.ruleTag?.let(viewModel::deleteRule)
                    ruleToDelete = null
                }) { Text(stringResource(R.string.rule_delete_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { ruleToDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    val list = rules
    when {
        list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            LoadingIndicator()
        }

        list.isEmpty() -> EmptyRules()

        else -> Column(Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.routing_rules_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
            RulesList(
                rules = list,
                onEdit = { rule ->
                    // ruleTag == null только у "старых" правил до нормализации во ViewModel
                    rule.ruleTag?.let {
                        navController.navigate(
                            SettingsSubDestination.RoutingRuleEdit(viewModel.profileId, it)
                        )
                    }
                },
                onDelete = { ruleToDelete = it },
                onReorder = viewModel::setRules,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RulesList(
    rules: List<Rule>,
    onEdit: (Rule) -> Unit,
    onDelete: (Rule) -> Unit,
    onReorder: (List<Rule>) -> Unit,
    modifier: Modifier = Modifier,
) {
    var ordered by remember(rules) { mutableStateOf(rules) }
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
        itemsIndexed(ordered, key = { index, rule -> rule.listKey(index) }) { index, rule ->
            ReorderableItem(reorderState, key = rule.listKey(index)) { isDragging ->
                RuleCard(
                    rule = rule,
                    isDragging = isDragging,
                    shapes = ListItemDefaults.segmentedShapes(index, ordered.size),
                    dragHandle = Modifier.draggableHandle(
                        onDragStarted = {
                            haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                        },
                        onDragStopped = {
                            haptic.performHapticFeedback(HapticFeedbackType.GestureEnd)
                            if (ordered != rules) onReorder(ordered)
                        },
                    ),
                    onClick = { onEdit(rule) },
                    onDelete = { onDelete(rule) },
                )
            }
        }
    }
}

@Composable
private fun RuleCard(
    rule: Rule,
    isDragging: Boolean,
    shapes: ListItemShapes,
    dragHandle: Modifier,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val action = RuleAction.fromTag(rule.outboundTag)
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "ruleDragScale"
    )
    val scheme = MaterialTheme.colorScheme
    val (iconContainer, iconTint) = when (action) {
        RuleAction.Proxy -> scheme.primaryContainer to scheme.onPrimaryContainer
        RuleAction.Direct -> scheme.secondaryContainer to scheme.onSecondaryContainer
        RuleAction.Block -> scheme.errorContainer to scheme.onErrorContainer
    }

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
            Surface(shape = action.iconShape(), color = iconContainer, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = action.icon,
                        contentDescription = stringResource(action.label),
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.rule_delete),
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = dragHandle.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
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
                text = rule.title(),
                style = MaterialTheme.typography.titleMediumEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = rule.subtitle(),
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyRules() {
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
                    imageVector = Icons.AutoMirrored.Rounded.AltRoute,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
        Text(
            text = stringResource(R.string.routing_rules_empty_title),
            style = MaterialTheme.typography.headlineSmallEmphasized
        )
        Text(
            text = stringResource(R.string.routing_rules_empty_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun Rule.listKey(index: Int): String = ruleTag ?: "idx-$index"

@Composable
private fun RuleAction.iconShape(): Shape = when (this) {
    RuleAction.Proxy -> MaterialShapes.Cookie9Sided.toShape()
    RuleAction.Direct -> MaterialShapes.Pill.toShape()
    RuleAction.Block -> MaterialShapes.SoftBurst.toShape()
}

@Composable
private fun Rule.title(): String {
    val entries = domain + ip
    val main = entries.firstOrNull()
        ?: port?.let { stringResource(R.string.rule_title_port, it) }
        ?: protocol.firstOrNull()?.uppercase()
        ?: network?.uppercase()
        ?: stringResource(R.string.rule_title_any)
    return if (entries.size > 1) {
        stringResource(R.string.rule_title_more, main, entries.size - 1)
    } else main
}

@Composable
private fun Rule.subtitle(): String {
    val parts = buildList {
        add(stringResource(RuleAction.fromTag(outboundTag).label))
        if (domain.isNotEmpty()) add(stringResource(R.string.rule_detail_domains, domain.size))
        if (ip.isNotEmpty()) add(stringResource(R.string.rule_detail_ips, ip.size))
        port?.let { add(stringResource(R.string.rule_detail_port, it)) }
        network?.let { add(it.uppercase()) }
        if (protocol.isNotEmpty()) add(protocol.joinToString("/"))
    }
    return parts.joinToString(" · ")
}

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