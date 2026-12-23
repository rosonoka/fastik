package ru.deltadelete.fastikvpn

import android.os.Bundle
import android.os.Parcelable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint
import dev.olshevski.navigation.reimagined.NavBackHandler
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.NavHost
import dev.olshevski.navigation.reimagined.rememberNavController
import kotlinx.parcelize.Parcelize
import ru.deltadelete.fastikvpn.ui.navigation.AppBarState
import ru.deltadelete.fastikvpn.ui.pages.HomePage
import ru.deltadelete.fastikvpn.ui.navigation.BottomBar
import ru.deltadelete.fastikvpn.ui.navigation.LocalAppBarState
import ru.deltadelete.fastikvpn.ui.navigation.TitleBar
import ru.deltadelete.fastikvpn.ui.pages.SettingsPage
import ru.deltadelete.fastikvpn.ui.pages.connections.ConnectionsPage
import ru.deltadelete.fastikvpn.viewmodel.pages.SettingsViewModel
import ru.deltadelete.fastikvpn.ui.theme.FastikVPNTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BuildContent()
        }
    }
}

@Composable
@Preview
fun BuildContent(
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    val resources = LocalResources.current
    val currentTheme by settingsViewModel.themeState.collectAsState()
    val appBarState = remember { AppBarState() }

    FastikVPNTheme(currentTheme) {
        CompositionLocalProvider(LocalAppBarState provides appBarState) {

            val controller =
                rememberNavController<AppDestination>(startDestination = TopLevelDestination.Connect)
            val currentDestination = controller.backstack.entries.last().destination
            val rootDests = remember { TopLevelDestination.getEntries() }

            LaunchedEffect(currentDestination) {
                appBarState.title = resources.getString(currentDestination.title)
                appBarState.showBackButton = currentDestination.showBackButton
                appBarState.showBottomBar = currentDestination.showNavBar
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TitleBar(controller)
                },
                floatingActionButton = appBarState.fab,
                floatingActionButtonPosition = appBarState.fabPosition,
                bottomBar = {
                    AnimatedVisibility(
                        appBarState.showBottomBar,
                        enter = fadeIn(animationSpec = tween(200)) +
                                slideInVertically(animationSpec = tween(200)) { it / 2},
                        exit = fadeOut(animationSpec = tween(150)) +
                                slideOutVertically(animationSpec = tween(150)) { it / 2}
                    ) {
                        BottomBar(controller, currentDestination, rootDests)
                    }
                }
            ) { innerPadding ->
                NavBackHandler(controller)
                NavHost(
                    controller,
                    modifier = Modifier.padding(innerPadding)
                ) { destination ->
                    destination.compose(controller)
                }
            }
        }
    }
}

interface AppDestination : Parcelable {
    @get:StringRes
    val title: Int
    val showBackButton: Boolean
    val showNavBar: Boolean

    @Composable
    fun compose(navController: NavController<AppDestination>)
}

sealed class TopLevelDestination(
    val label: Int,
    override val title: Int,
    val icon: () -> ImageVector,
    val selectedIcon: () -> ImageVector,
    override val showBackButton: Boolean = false,
    override val showNavBar: Boolean = true,
) : AppDestination {
    val hidden: Boolean = false

    @Parcelize
    data object Connect : TopLevelDestination(
        label = R.string.nav_label_connect_page,
        title = R.string.nav_title_connect_page,
        icon = { Icons.Outlined.PowerSettingsNew },
        selectedIcon = { Icons.Rounded.PowerSettingsNew }
    ) {
        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            HomePage()
        }
    }

    @Parcelize
    data object Subscriptions : TopLevelDestination(
        label = R.string.nav_label_subscriptions_page,
        title = R.string.nav_title_subscriptions_page,
        icon = { Icons.Outlined.Storage },
        selectedIcon = { Icons.Rounded.Storage }
    ) {
        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            ConnectionsPage(navController)
        }
    }

    @Parcelize
    data object Settings : TopLevelDestination(
        label = R.string.nav_label_settings_page,
        title = R.string.nav_title_settings_page,
        icon = { Icons.Outlined.Settings },
        selectedIcon = { Icons.Rounded.Settings }
    ) {
        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            SettingsPage(navController)
        }
    }

    companion object {
        @JvmStatic
        fun getEntries(): List<TopLevelDestination> {
            return TopLevelDestination::class.nestedClasses.filter { !it.isCompanion }
                .map { it.objectInstance as TopLevelDestination }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}
