package ru.deltadelete.fastikvpn

import android.os.Bundle
import android.os.Parcelable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import dev.olshevski.navigation.reimagined.NavHost
import dev.olshevski.navigation.reimagined.rememberNavController
import kotlinx.parcelize.Parcelize
import ru.deltadelete.fastikvpn.ui.navigation.AppBarState
import ru.deltadelete.fastikvpn.ui.pages.HomePage
import ru.deltadelete.fastikvpn.ui.navigation.BottomBar
import ru.deltadelete.fastikvpn.ui.navigation.LocalAppBarState
import ru.deltadelete.fastikvpn.ui.navigation.TitleBar
import ru.deltadelete.fastikvpn.ui.pages.SettingsPage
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
                rememberNavController<TopLevelDestination>(startDestination = TopLevelDestination.Connect)
            val currentDestination = controller.backstack.entries.last().destination
            val rootDests = remember { TopLevelDestination.getEntries() }

            LaunchedEffect(currentDestination) {
                appBarState.title = resources.getString(currentDestination.title)
            }

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TitleBar()
                },
                bottomBar = {
                    if (appBarState.showBottomBar) {
                        BottomBar(controller, currentDestination, rootDests)
                    }
                }
            ) { innerPadding ->
                NavHost(
                    controller,
                    modifier = Modifier.padding(innerPadding)
                ) { destination ->
                    destination.compose()
                }
            }
        }
    }
}

sealed class TopLevelDestination(
    val label: Int,
    val title: Int,
    val icon: () -> ImageVector,
    val selectedIcon: () -> ImageVector,
) : Parcelable {
    val hidden: Boolean = false

    @Parcelize
    data object Connect : TopLevelDestination(
        label = R.string.nav_label_connect_page,
        title = R.string.nav_title_connect_page,
        icon = { Icons.Outlined.PowerSettingsNew },
        selectedIcon = { Icons.Rounded.PowerSettingsNew }
    ) {
        @Composable
        override fun compose() {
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
        override fun compose() {
            Greeting(name = "Servers screen")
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
        override fun compose() {
            SettingsPage()
        }
    }

    @Composable
    abstract fun compose()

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
