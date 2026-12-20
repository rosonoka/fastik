package ru.deltadelete.fastikvpn.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.FabPosition
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.pop
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.R

@Composable
fun TitleBar(navController: NavController<AppDestination>) {
    val state = LocalAppBarState.current
    TopAppBar(
        scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(),
        navigationIcon = {
            AnimatedVisibility(
                visible = state.showBackButton,
                enter = fadeIn(animationSpec = tween(200)) +
                        expandHorizontally(animationSpec = tween(200)),
                exit = fadeOut(animationSpec = tween(150)) +
                        shrinkHorizontally(animationSpec = tween(150))
            ) {
                IconButton({
                    navController.pop()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.navigate_back)
                    )
                }
            }
        },
        title = {
            AnimatedContent(
                targetState = state.title,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(220, delayMillis = 90)) +
                            slideInVertically(animationSpec = tween(220)) { it / 4 })
                        .togetherWith(
                            fadeOut(animationSpec = tween(90)) +
                                    slideOutVertically(animationSpec = tween(150)) { -it / 4 }
                        )
                },
                label = "TopAppBarTitleAnimatedContent"
            ) { currentTitle ->
                Text(text = currentTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        actions = state.actions
    )
}

@Stable
class AppBarState {
    var title by mutableStateOf("")
    var showBottomBar by mutableStateOf(true)
    var actions by mutableStateOf<@Composable RowScope.() -> Unit>({})
    var showBackButton by mutableStateOf(false)
    var fab: @Composable () -> Unit by mutableStateOf({})
    var fabPosition: FabPosition by mutableStateOf(FabPosition.End)
}

val LocalAppBarState = staticCompositionLocalOf<AppBarState> {
    error("No AppBarState provided")
}