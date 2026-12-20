package ru.deltadelete.fastikvpn.ui.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.moveToTop
import dev.olshevski.navigation.reimagined.navigate
import dev.olshevski.navigation.reimagined.rememberNavController
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.TopLevelDestination
import ru.deltadelete.fastikvpn.ui.theme.LocalCustomColors

@Composable
fun BottomBar(
    controller: NavController<AppDestination> = rememberNavController<AppDestination>(
        startDestination = TopLevelDestination.Connect
    ),
    currentDestination: AppDestination = controller.backstack.entries.last().destination,
    items: List<TopLevelDestination>
) {
    val customColors = LocalCustomColors.current

    NavigationBar {
        items.forEach { destination ->
            val isSelected = currentDestination == destination

            NavigationBarItem(
                selected = isSelected,
                onClick = {
                    if (!controller.moveToTop { it == destination }) {
                        controller.navigate(destination)
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (isSelected) destination.selectedIcon() else destination.icon(),
                        contentDescription = stringResource(destination.label)
                    )
                },
                label = { Text(stringResource(destination.label)) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSurface,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                    unselectedIconColor = customColors.brandTitleColor,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = customColors.actionButtonColor.copy(alpha = 0.55f),
                ),
            )
        }
    }
}