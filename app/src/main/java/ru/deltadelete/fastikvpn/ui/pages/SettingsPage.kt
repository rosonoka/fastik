package ru.deltadelete.fastikvpn.ui.pages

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
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.moveToTop
import dev.olshevski.navigation.reimagined.navigate
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.settings.AppTheme
import ru.deltadelete.fastikvpn.ui.component.ButtonGroup
import ru.deltadelete.fastikvpn.ui.component.LinkItem
import ru.deltadelete.fastikvpn.ui.component.SettingsListItem
import ru.deltadelete.fastikvpn.ui.component.SwitchItem
import ru.deltadelete.fastikvpn.ui.component.settingsGroup
import ru.deltadelete.fastikvpn.ui.pages.routing.RoutingProfileEditPage
import ru.deltadelete.fastikvpn.ui.pages.routing.RoutingProfilesPage
import ru.deltadelete.fastikvpn.ui.pages.routing.RoutingRuleEditPage
import ru.deltadelete.fastikvpn.ui.pages.routing.RoutingRulesPage
import ru.deltadelete.fastikvpn.ui.utils.rememberGyroscopeOffset
import ru.deltadelete.fastikvpn.ui.utils.shaders.WATER_SHADER
import ru.deltadelete.fastikvpn.viewmodel.pages.SettingsViewModel
import kotlin.math.PI

@Composable
fun SettingsPage(
    navController: NavController<AppDestination>,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val themeGroupTitle = stringResource(R.string.settings_group_theme)
    val coreGroupTitle = stringResource(R.string.settings_group_core)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.Top),
        horizontalAlignment = Alignment.Start,
        modifier = Modifier.fillMaxSize(),
    ) {
        themeSettingsGroup(themeGroupTitle, viewModel)
        coreSettingsGroup(coreGroupTitle, navController)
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


fun LazyListScope.themeSettingsGroup(title: String, viewModel: SettingsViewModel) {
    settingsGroup(title) {
        val resources = LocalResources.current
        val currentTheme by viewModel.themeState.collectAsState()
        val currentThemePlain by remember { derivedStateOf { currentTheme.toPlain() } }
        val themes = remember { AppTheme.entries.filter { !it.isDynamic } }
        val themeNames = remember {
            AppTheme.entries.associateWith { resources.getString(it.translationKey) }
        }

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

        ExposedDropdownMenuBox(
            modifier = Modifier.fillMaxWidth(),
            expanded = expanded,
            onExpandedChange = { expanded = it }) {
            LinkItem(
                modifier = Modifier.clickable { expanded = !expanded },
                icon = {
                    Icon(Icons.Filled.Language, contentDescription = null)
                },
                title = stringResource(R.string.language),
                subtitle = currentLanguage.label,
            ) {
                expanded = !expanded
            }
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
}

fun LazyListScope.coreSettingsGroup(
    title: String,
    navController: NavController<AppDestination>,
) {
    settingsGroup(title) {
        LinkItem(
            title = stringResource(R.string.title_routing_page),
            subtitle = stringResource(R.string.title_routing_page_desc),
            icon = { Icon(Icons.Rounded.Route, contentDescription = null) }
        ) {
            if (!navController.moveToTop { it == SettingsSubDestination.RoutingProfiles }) {
                navController.navigate(SettingsSubDestination.RoutingProfiles)
            }
        }

        LinkItem(
            title = stringResource(R.string.title_dns_page),
            subtitle = stringResource(R.string.title_dns_page_desc),
            icon = { Icon(Icons.Rounded.Dns, contentDescription = null) }
        ) {
            if (!navController.moveToTop { it == SettingsSubDestination.DnsSettings }) {
                navController.navigate(SettingsSubDestination.DnsSettings)
            }
        }

        LinkItem(
            title = stringResource(R.string.title_warp_page),
            subtitle = stringResource(R.string.title_warp_page_desc),
            icon = { Icon(Icons.Rounded.Cloud, contentDescription = null) }
        ) {
            if (!navController.moveToTop { it == SettingsSubDestination.Warp }) {
                navController.navigate(SettingsSubDestination.Warp)
            }
        }
    }
}

data class Language(val tag: String?, val label: String)

sealed interface SettingsSubDestination : AppDestination {
    @Parcelize
    data object RoutingProfiles : SettingsSubDestination {
        @IgnoredOnParcel
        override val title: Int = R.string.title_routing_page

        @IgnoredOnParcel
        override val showBackButton: Boolean = true

        @IgnoredOnParcel
        override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            RoutingProfilesPage(navController)
        }
    }

    @Parcelize
    data class RoutingProfileEdit(
        val profileId: Int
    ) : SettingsSubDestination {
        @IgnoredOnParcel
        override val title: Int = R.string.title_routing_edit_page

        @IgnoredOnParcel
        override val showBackButton: Boolean = true

        @IgnoredOnParcel
        override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            RoutingProfileEditPage(
                navController,
                hiltViewModel(defaultArguments = bundleOf("profile_id" to profileId))
            )
        }
    }

    @Parcelize
    data class RoutingRules(val profileId: Int) : SettingsSubDestination {
        @IgnoredOnParcel
        override val title: Int = R.string.title_routing_rules_page

        @IgnoredOnParcel
        override val showBackButton: Boolean = true

        @IgnoredOnParcel
        override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            RoutingRulesPage(
                navController,
                hiltViewModel(defaultArguments = bundleOf("profile_id" to profileId))
            )
        }
    }

    @Parcelize
    data class RoutingRuleEdit(val profileId: Int, val ruleId: String?) : SettingsSubDestination {
        @IgnoredOnParcel
        override val title: Int =
            if (ruleId == null) R.string.title_routing_rule_add_page else R.string.title_routing_rule_edit_page

        @IgnoredOnParcel
        override val showBackButton: Boolean = true

        @IgnoredOnParcel
        override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            RoutingRuleEditPage(
                navController,
                hiltViewModel(
                    defaultArguments = bundleOf(
                        "profile_id" to profileId,
                        "rule_id" to ruleId
                    )
                )
            )
        }
    }

    @Parcelize
    data object DnsSettings : SettingsSubDestination {
        @IgnoredOnParcel override val title: Int = R.string.title_dns_page
        @IgnoredOnParcel override val showBackButton: Boolean = true
        @IgnoredOnParcel override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) { DnsSettingsPage() }
    }

    @Parcelize
    data object Warp : SettingsSubDestination {
        @IgnoredOnParcel override val title: Int = R.string.title_warp_page
        @IgnoredOnParcel override val showBackButton: Boolean = true
        @IgnoredOnParcel override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) { WarpSettingsPage() }
    }

//
//    @Parcelize
//    data object About : SettingsSubDestination {
//        @IgnoredOnParcel override val title: Int = R.string.title_about_page
//        @IgnoredOnParcel override val showBackButton: Boolean = true
//        @IgnoredOnParcel override val showNavBar: Boolean = false
//
//        @Composable
//        override fun compose(navController: NavController<AppDestination>) { AboutPage() }
//    }
}
