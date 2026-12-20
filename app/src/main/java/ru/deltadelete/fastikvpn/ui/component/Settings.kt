package ru.deltadelete.fastikvpn.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemElevation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.alorma.compose.settings.ui.expressive.SettingsButtonGroup
import com.alorma.compose.settings.ui.expressive.SettingsCheckbox
import com.alorma.compose.settings.ui.expressive.SettingsGroup
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import com.alorma.compose.settings.ui.expressive.SettingsRadioButton
import com.alorma.compose.settings.ui.expressive.SettingsSwitch

@Composable
fun ListItemDefaults.expressiveSegmentedColors() = ListItemDefaults.segmentedColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
)

fun LazyListScope.settingsGroup(
    title: String,
    enabled: Boolean = true,
    paddingValues: PaddingValues = PaddingValues(16.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
    content: @Composable (SettingsGroupScope.() -> Unit),
) {
    item {
        val scope: SettingsGroupScope = remember { SettingsGroupScopeImpl() }
        SettingsGroup(
            contentPadding = paddingValues,
            verticalArrangement = verticalArrangement,
            enabled = enabled,
            title = { Text(text = title) }
        ) {
            scope.content()
        }
    }
}

interface SettingsGroupScope {
    var count: Int
}

class SettingsGroupScopeImpl : SettingsGroupScope {
    private var _count = mutableIntStateOf(0)

    override var count: Int
        get() = _count.intValue
        set(value) {
            _count.intValue = value
        }
}

@Composable
fun SettingsGroupScope.SwitchItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    icon: @Composable () -> Unit,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val index = remember {
        count++
    }
    SettingsSwitch(
        checked,
        modifier = modifier,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.expressiveSegmentedColors(),
        icon = icon,
        title = { Text(title) },
        subtitle = { Text(subtitle) },
        onCheckedChange = onCheckedChange,
    )
}

@Composable
@Suppress("unused")
fun SettingsGroupScope.LinkItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    val index = remember {
        count++
    }
    SettingsMenuLink(
        title = { Text(title) },
        subtitle = { Text(subtitle) },
        modifier = modifier,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.expressiveSegmentedColors(),
        icon = icon,
        onClick = onClick,
    )
}

@Composable
@Suppress("unused")
fun SettingsGroupScope.CheckboxItem(
    checked: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    enabled: Boolean = true,
    icon: @Composable (() -> Unit) = {},
    onCheckedChange: (Boolean) -> Unit,
) {
    val index = remember {
        count++
    }
    SettingsCheckbox(
        state = checked,
        modifier = modifier,
        onCheckedChange = onCheckedChange,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.expressiveSegmentedColors(),
        title = { Text(title) },
        subtitle = { Text(subtitle) },
        enabled = true,
        icon = icon
    )
}

@Composable
@Suppress("unused")
fun SettingsGroupScope.RadioItem(
    checked: Boolean,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    enabled: Boolean = true,
    icon: @Composable (() -> Unit) = {},
    onClick: () -> Unit,
) {
    val index = remember {
        count++
    }
    SettingsRadioButton(
        checked,
        modifier = modifier,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.expressiveSegmentedColors(),
        enabled = enabled,
        title = { Text(title) },
        subtitle = { Text(subtitle) },
        icon = icon,
        onClick = onClick,
    )
}

@Composable
inline fun <reified T> SettingsGroupScope.ButtonGroup(
    options: List<T>,
    title: String,
    selectedItem: T,
    modifier: Modifier = Modifier,
    subtitle: String = "",
    noinline onOptionSelected: (T) -> Unit,
    noinline nameProvider: (T) -> CharSequence = { item -> "$item" },
    noinline icon: @Composable (() -> Unit)? = null,
) {
    val index = remember {
        count++
    }

    SettingsButtonGroup(
        shapes = ListItemDefaults.segmentedShapes(index, count),
        colors = ListItemDefaults.expressiveSegmentedColors(),
        title = { Text(title) },
        subtitle = { Text(subtitle) },
        icon = icon,
        items = options,
        itemTitleMap = nameProvider,
        selectedItem = selectedItem,
        onItemSelected = onOptionSelected,
        modifier = modifier
    )
}

@Composable
fun SettingsGroupScope.SettingsListItem(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingContent: @Composable (() -> Unit)? = null,
    trailingContent: @Composable (() -> Unit)? = null,
    overlineContent: @Composable (() -> Unit)? = null,
    supportingContent: @Composable (() -> Unit)? = null,
    verticalAlignment: Alignment.Vertical = ListItemDefaults.verticalAlignment(),
    colors: ListItemColors = ListItemDefaults.expressiveSegmentedColors(),
    elevation: ListItemElevation = ListItemDefaults.elevation(),
    contentPadding: PaddingValues = ListItemDefaults.ContentPadding,
    content: @Composable () -> Unit,
) {
    val index = remember {
        count++
    }
    SegmentedListItem(
        ListItemDefaults.segmentedShapes(index, count),
        modifier,
        enabled,
        leadingContent,
        trailingContent,
        overlineContent,
        supportingContent,
        verticalAlignment,
        colors,
        elevation,
        contentPadding,
        content
    )
}