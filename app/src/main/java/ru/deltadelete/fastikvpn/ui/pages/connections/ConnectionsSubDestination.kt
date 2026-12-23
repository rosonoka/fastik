@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package ru.deltadelete.fastikvpn.ui.pages.connections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.bundleOf
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.R

sealed interface ConnectionsSubDestination : AppDestination {
    @Parcelize
    data class ConnectionEdit(val connectionId: Int?) : ConnectionsSubDestination {
        @IgnoredOnParcel
        override val title: Int = R.string.title_connection_edit_page
        @IgnoredOnParcel
        override val showBackButton: Boolean = true
        @IgnoredOnParcel
        override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            ConnectionEditPage(
                navController,
                hiltViewModel(defaultArguments = bundleOf("connection_id" to (connectionId ?: -1)))
            )
        }
    }

    @Parcelize
    data object Account : ConnectionsSubDestination {
        @IgnoredOnParcel override val title: Int = R.string.title_account_page
        @IgnoredOnParcel override val showBackButton: Boolean = true
        @IgnoredOnParcel override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            AccountPage(navController)
        }
    }

    @Parcelize
    data object QrImport : ConnectionsSubDestination {
        @IgnoredOnParcel
        override val title: Int = R.string.title_qr_import_page
        @IgnoredOnParcel
        override val showBackButton: Boolean = true
        @IgnoredOnParcel
        override val showNavBar: Boolean = false

        @Composable
        override fun compose(navController: NavController<AppDestination>) {
            PlaceholderPage()
        }
    }
}

/** Заглушка */
@Composable
fun PlaceholderPage(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = MaterialShapes.Cookie9Sided.toShape(),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(120.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Construction,
                        contentDescription = null,
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Text(
                text = stringResource(R.string.stub_coming_soon),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}