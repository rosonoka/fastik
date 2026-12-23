@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package ru.deltadelete.fastikvpn.ui.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.settings.SettingsRepository
import ru.deltadelete.fastikvpn.data.settings.WarpField
import ru.deltadelete.fastikvpn.data.settings.WarpSettings
import ru.deltadelete.fastikvpn.data.settings.WarpTransport
import ru.deltadelete.fastikvpn.data.settings.invalidFields
import ru.deltadelete.fastikvpn.ui.pages.connections.FormTextField
import ru.deltadelete.fastikvpn.ui.pages.routing.ConnectedChoiceRow
import ru.deltadelete.fastikvpn.ui.pages.routing.FieldError
import javax.inject.Inject

@Composable
fun WarpSettingsPage(
    viewModel: WarpSettingsViewModel = hiltViewModel(),
) {
    val draft = viewModel.draft
    if (draft == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { LoadingIndicator() }
        return
    }

    val invalid = remember(draft) { draft.invalidFields() }
    var showPrivateKey by rememberSaveable { mutableStateOf(false) }
    val canToggle = draft.enabled || invalid.isEmpty()

    // Ошибку показываем, только если поле не пустое: пустые поля просто блокируют включение
    fun fieldError(field: WarpField, value: String, @androidx.annotation.StringRes res: Int): FieldError? =
        if (field in invalid && value.isNotBlank()) FieldError(res) else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = draft.enabled,
                        enabled = canToggle,
                        role = Role.Switch,
                        onValueChange = { viewModel.update { copy(enabled = it) } }
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.warp_enable_title),
                        style = MaterialTheme.typography.titleMediumEmphasized
                    )
                    Text(
                        text = stringResource(
                            if (canToggle) R.string.warp_enable_desc else R.string.warp_enable_blocked
                        ),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(checked = draft.enabled, onCheckedChange = null, enabled = canToggle)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionTitle(stringResource(R.string.warp_section_transport))
            ConnectedChoiceRow(
                options = WarpTransport.entries,
                selected = draft.transport,
                onSelect = { picked -> viewModel.update { copy(transport = picked) } },
            ) { transport ->
                Text(
                    text = stringResource(
                        when (transport) {
                            WarpTransport.Http2 -> R.string.warp_transport_http2
                            WarpTransport.Http3 -> R.string.warp_transport_http3
                        }
                    ),
                    maxLines = 1
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionTitle(stringResource(R.string.warp_section_connection))
            FormTextField(
                value = draft.sni,
                onValueChange = { viewModel.update { copy(sni = it) } },
                label = stringResource(R.string.warp_field_sni),
                hint = stringResource(R.string.warp_hint_sni),
                error = fieldError(WarpField.Sni, draft.sni, R.string.warp_error_sni),
                keyboardType = KeyboardType.Uri,
            )
            OutlinedTextField(
                value = draft.privateKey,
                onValueChange = { viewModel.update { copy(privateKey = it) } },
                singleLine = true,
                label = { Text(stringResource(R.string.warp_field_private_key)) },
                isError = fieldError(WarpField.PrivateKey, draft.privateKey, R.string.warp_error_key) != null,
                supportingText = {
                    if (fieldError(WarpField.PrivateKey, draft.privateKey, R.string.warp_error_key) != null) {
                        Text(stringResource(R.string.warp_error_key))
                    }
                },
                visualTransformation = if (showPrivateKey) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Password
                ),
                trailingIcon = {
                    IconButton(onClick = { showPrivateKey = !showPrivateKey }) {
                        Icon(
                            imageVector = if (showPrivateKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = stringResource(
                                if (showPrivateKey) R.string.warp_hide_key else R.string.warp_show_key
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            FormTextField(
                value = draft.publicKey,
                onValueChange = { viewModel.update { copy(publicKey = it) } },
                label = stringResource(R.string.warp_field_public_key),
                error = fieldError(WarpField.PublicKey, draft.publicKey, R.string.warp_error_key),
                keyboardType = KeyboardType.Ascii,
            )
            FormTextField(
                value = viewModel.addressesText,
                onValueChange = viewModel::updateAddresses,
                label = stringResource(R.string.warp_field_addresses),
                hint = stringResource(R.string.warp_hint_addresses),
                error = fieldError(WarpField.Addresses, viewModel.addressesText, R.string.warp_error_addresses),
                keyboardType = KeyboardType.Ascii,
                singleLine = false,
                minLines = 2,
            )
        }

        Text(
            text = stringResource(R.string.warp_note_reconnect),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmallEmphasized,
        color = MaterialTheme.colorScheme.primary
    )
}

@HiltViewModel
class WarpSettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {
    var draft by mutableStateOf<WarpSettings?>(null)
        private set

    var addressesText by mutableStateOf("")
        private set

    init {
        viewModelScope.launch {
            val loaded = settings.warp.first()
            draft = loaded
            addressesText = loaded.addresses.joinToString("\n")
        }
    }

    fun update(block: WarpSettings.() -> WarpSettings) {
        val updated = (draft ?: return).block()
        draft = updated
        viewModelScope.launch { settings.updateWarp { updated } }
    }

    fun updateAddresses(text: String) {
        addressesText = text
        val parsed = text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        update { copy(addresses = parsed) }
    }
}