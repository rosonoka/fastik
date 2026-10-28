package ru.deltadelete.fastikvpn.ui.pages

import android.app.Application
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoMode
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemElevation
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.application
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.alorma.compose.settings.ui.expressive.SettingsButtonGroup
import com.alorma.compose.settings.ui.expressive.SettingsCheckbox
import com.alorma.compose.settings.ui.expressive.SettingsGroup
import com.alorma.compose.settings.ui.expressive.SettingsMenuLink
import com.alorma.compose.settings.ui.expressive.SettingsRadioButton
import com.alorma.compose.settings.ui.expressive.SettingsSwitch
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.LocaleHelper
import ru.deltadelete.fastikvpn.data.theme.ThemeRepository
import ru.deltadelete.fastikvpn.ui.theme.AppTheme
import ru.deltadelete.fastikvpn.ui.utils.rememberGyroscopeOffset
import ru.deltadelete.fastikvpn.ui.utils.shaders.WATER_SHADER
import javax.inject.Inject
import kotlin.math.PI

@Composable
fun SettingsPage(
    viewModel: SettingsViewModel = viewModel()
) {
    val currentTheme by viewModel.themeState.collectAsState()
    val currentThemePlain by remember { derivedStateOf { currentTheme.toPlain() } }
    val themes = AppTheme.entries.filter { !it.isDynamic }
    val themeNames = AppTheme.entries.associateWith { stringResource(it.translationKey) }

    val themeGroupTitle = stringResource(R.string.settings_group_theme)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top),
        horizontalAlignment = Alignment.Start,
        modifier = Modifier.fillMaxSize(),
        /*contentPadding = PaddingValues(16.dp),*/
    ) {
        settingsGroup(themeGroupTitle) {
            ButtonGroup(
                title = stringResource(R.string.settings_group_theme_theme_picker_title),
                options = themes,
                selectedItem = currentThemePlain,
                onOptionSelected = { value ->
                    if (currentTheme.isDynamic) {
                        viewModel.setTheme(value.toDynamic())
                    } else {
                        viewModel.setTheme(value.toPlain())
                    }
                },
                // Интересно вывалятся ли кишочки, если все таки не будет значения по ключу
                nameProvider = { value -> themeNames[value].toString() },
                icon = { Icon(imageVector = currentTheme.icon, contentDescription = null) }
            )

            SwitchItem(
                title = stringResource(R.string.dynamic_theme_toggle),
                subtitle = stringResource(R.string.dynamic_theme_toggle_desc),
                icon = { Icon(Icons.Filled.AutoMode, contentDescription = null) },
                checked = currentTheme.isDynamic
            ) {
                if (it) {
                    viewModel.setTheme(currentTheme.toDynamic())
                } else {
                    viewModel.setTheme(currentTheme.toPlain())
                }
            }

            val selectedLanguage by viewModel.selectedLanguage.collectAsState()
            val languages = viewModel.supportedLanguages
            val currentLanguage =
                languages.firstOrNull { it.tag == selectedLanguage } ?: languages.first()
            var expanded by remember { mutableStateOf(false) }

            SettingsListItem(
                modifier = Modifier.clickable { expanded = !expanded },
                leadingContent = {
                    Icon(Icons.Filled.Language, contentDescription = null)
                },
                supportingContent = {
                    ExposedDropdownMenuBox(
                        modifier = Modifier.fillMaxWidth(),
                        expanded = expanded,
                        onExpandedChange = { expanded = it }) {
                        Text(currentLanguage.label)
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false },
                            containerColor = MenuDefaults.groupStandardContainerColor,
                            shape = MenuDefaults.standaloneGroupShape,
                        ) {
                            languages.forEachIndexed { index, language ->
                                SelectableDropdownMenuItem(
                                    text = { Text(language.label) },
                                    selected = language == currentLanguage,
                                    onClick = { viewModel.setLanguage(language.tag) },
                                    shapes = MenuDefaults.itemShape(index, languages.size),
                                    selectedLeadingIcon = {
                                        Icon(
                                            Icons.Filled.Check,
                                            modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                                            contentDescription = null,
                                        )
                                    },
                                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                                )
                            }
                        }
                    }
                }
            ) {
                Text(stringResource(R.string.language))
            }
        }

        settingsGroup("Shader (Experimental)") {

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val shader = remember { RuntimeShader(WATER_SHADER) }
                val brush = remember { ShaderBrush(shader) }

                val rawOffset by rememberGyroscopeOffset(sensitivity = 1f)
                val smoothOffset by animateOffsetAsState(
                    targetValue = rawOffset, animationSpec = spring(stiffness = 100f)
                )
                val infiniteTransition = rememberInfiniteTransition(label = "waves")
                val time by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = (4 * PI).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(6000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "time"
                )

                SettingsListItem(leadingContent = {
                    Icon(
                        Icons.Filled.DeveloperMode, contentDescription = null
                    )
                }, supportingContent = {
                    Canvas(
                        modifier = Modifier
                            .size(256.dp)
                            .clip(CircleShape)
                            .onSizeChanged { size ->
                                shader.setFloatUniform(
                                    "uSize", size.width.toFloat(), size.height.toFloat()
                                )
                            }) {
                        shader.setFloatUniform("uSize", size.width, size.height)
                        shader.setFloatUniform("uTime", time)
                        shader.setFloatUniform("uGravity", -smoothOffset.x, smoothOffset.y)
                        drawCircle(brush)
                    }
                }, overlineContent = {
                    Text(rawOffset.toString())
                }) {
                    Text("Gyro")
                }
            } else {
                Text("Shaders aren't supported on your Android version.")
            }
        }
    }
}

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
@OptIn(ExperimentalMaterial3Api::class)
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
        enabled = enabled,
        title = { Text(title) },
        subtitle = { Text(subtitle) },
        icon = icon,
        onClick = onClick,
    )
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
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
    colors: ListItemColors = ListItemDefaults.segmentedColors(),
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

data class Language(val tag: String?, val label: String)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    application: Application,
    private val repository: ThemeRepository
) : AndroidViewModel(application) {
    val themeState: StateFlow<AppTheme> = repository.themeFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppTheme.SYSTEM
    )

    val supportedLanguages = listOf(
        Language(null, "System"),
        Language("en", "English"),
        Language("ru", "Русский")
    )

    private val _selectedLanguage = MutableStateFlow(
        LocaleHelper.getCurrentLanguageTag(application)
    )

    val selectedLanguage: StateFlow<String?> = _selectedLanguage.asStateFlow()

    fun setTheme(theme: AppTheme) {
        viewModelScope.launch {
            repository.saveTheme(theme)
        }
    }

    fun setLanguage(tag: String?) {
        LocaleHelper.setAppLocale(application, tag)
        _selectedLanguage.value = tag
    }
}