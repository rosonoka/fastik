package ru.deltadelete.fastikvpn.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun TitleBar() {
    val state = LocalAppBarState.current
    TopAppBar(
        scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(),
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
}

val LocalAppBarState = staticCompositionLocalOf<AppBarState> {
    error("No AppBarState provided")
}