package ru.deltadelete.fastikvpn.ui.pages.connections

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.pop
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.deltadelete.fastikvpn.AppDestination
import ru.deltadelete.fastikvpn.R
import ru.deltadelete.fastikvpn.data.settings.SettingsRepository
import ru.deltadelete.fastikvpn.network.SubscriptionException
import ru.deltadelete.fastikvpn.network.SubscriptionException.Kind
import ru.deltadelete.fastikvpn.data.subscription.SubscriptionRepository
import ru.deltadelete.fastikvpn.network.ApiService
import ru.deltadelete.fastikvpn.ui.pages.routing.ConnectedChoiceRow
import javax.inject.Inject

enum class AccountMode(@StringRes val label: Int) {
    Login(R.string.account_mode_login),
    Register(R.string.account_mode_register),
}

/** Палитра цветов аккаунта */
private val AccountPalette: List<UInt> = listOf(
    0xE53935u, 0xD81B60u, 0x8E24AAu, 0x5E35B1u, 0x3949ABu,
    0x1E88E5u, 0x00ACC1u, 0x00897Bu, 0x43A047u, 0xF4511Eu,
)

@Composable
fun AccountPage(
    navController: NavController<AppDestination>,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val hasSession by viewModel.hasSavedSession.collectAsStateWithLifecycle()
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    val close: () -> Unit = { navController.pop() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (hasSession) {
            SavedSessionCard(
                busy = viewModel.loading,
                onUpdate = { viewModel.loginWithSavedToken(close) },
                onForget = viewModel::forgetSession,
            )
        }

        ConnectedChoiceRow(
            options = AccountMode.entries,
            selected = viewModel.mode,
            onSelect = viewModel::selectMode,
        ) { mode ->
            Text(text = stringResource(mode.label), maxLines = 1)
        }

        FormTextField(
            value = viewModel.login,
            onValueChange = { viewModel.login = it },
            label = stringResource(R.string.account_field_login),
            keyboardType = KeyboardType.Ascii,
        )

        OutlinedTextField(
            value = viewModel.password,
            onValueChange = { viewModel.password = it },
            singleLine = true,
            label = { Text(stringResource(R.string.account_field_password)) },
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password
            ),
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = stringResource(
                            if (passwordVisible) R.string.account_hide_password else R.string.account_show_password
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (viewModel.mode == AccountMode.Register) {
            FormTextField(
                value = viewModel.nicename,
                onValueChange = { viewModel.nicename = it },
                label = stringResource(R.string.account_field_nicename),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.account_field_color),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    color = MaterialTheme.colorScheme.primary
                )
                ColorPicker(selected = viewModel.color, onSelect = { viewModel.color = it })
            }
            FormTextField(
                value = viewModel.registerCode,
                onValueChange = { viewModel.registerCode = it },
                label = stringResource(R.string.account_field_register_code),
                keyboardType = KeyboardType.Ascii,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .toggleable(
                    value = viewModel.rememberMe,
                    role = Role.Switch,
                    onValueChange = { viewModel.rememberMe = it }
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(stringResource(R.string.account_remember), style = MaterialTheme.typography.bodyLarge)
            Switch(checked = viewModel.rememberMe, onCheckedChange = null)
        }

        viewModel.error?.let { message ->
            Text(
                text = stringResource(message.res, *message.args.toTypedArray()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Button(
            onClick = { viewModel.submit(close) },
            enabled = viewModel.canSubmit && !viewModel.loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                stringResource(
                    if (viewModel.mode == AccountMode.Login) R.string.account_submit_login
                    else R.string.account_submit_register
                )
            )
        }
        if (viewModel.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}

@Composable
private fun SavedSessionCard(busy: Boolean, onUpdate: () -> Unit, onForget: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.account_saved_title),
                style = MaterialTheme.typography.titleMediumEmphasized
            )
            Text(
                text = stringResource(R.string.account_saved_desc),
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onUpdate, enabled = !busy) {
                    Text(stringResource(R.string.account_saved_update))
                }
                OutlinedButton(onClick = onForget, enabled = !busy) {
                    Text(stringResource(R.string.account_saved_forget))
                }
            }
        }
    }
}

@Composable
private fun ColorPicker(selected: UInt, onSelect: (UInt) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AccountPalette.forEach { rgb ->
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color((0xFF000000u or rgb).toInt()))
                    .clickable(role = Role.RadioButton) { onSelect(rgb) },
                contentAlignment = Alignment.Center
            ) {
                if (rgb == selected) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                }
            }
        }
    }
}

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val api: ApiService,
    private val subscriptions: SubscriptionRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    var mode by mutableStateOf(AccountMode.Login)
        private set
    var login by mutableStateOf("")
    var password by mutableStateOf("")
    var nicename by mutableStateOf("")
    var color by mutableStateOf(AccountPalette.first())
    var registerCode by mutableStateOf("")
    var rememberMe by mutableStateOf(true)

    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<UiMessage?>(null)
        private set

    val canSubmit: Boolean
        get() = login.isNotBlank() && password.isNotEmpty() &&
                (mode == AccountMode.Login || (nicename.isNotBlank() && registerCode.isNotBlank()))

    val hasSavedSession: StateFlow<Boolean> = settings.accountToken
        .map { it != null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun selectMode(newMode: AccountMode) {
        mode = newMode
        error = null
    }

    /** Вход (для режима регистрации - сначала регистрация, затем вход) и добавление подписки. */
    fun submit(onSuccess: () -> Unit) = launchAuth(onSuccess) {
        if (mode == AccountMode.Register) {
            api.register(login.trim(), password, nicename.trim(), color, registerCode.trim()).getOrThrow()
        }
        val info = api.login(login.trim(), password, rememberMe).getOrThrow()
        if (rememberMe) settings.saveAccountToken(info.token)
        subscriptions.addOrRefresh(info.name, info.subUrl)
        password = ""
    }

    /** Повторный вход по сохраненному токену: обновляет подписку без пароля. */
    fun loginWithSavedToken(onSuccess: () -> Unit) = launchAuth(onSuccess) {
        val token = settings.accountToken.first() ?: return@launchAuth
        val info = api.login(token).getOrThrow()
        subscriptions.addOrRefresh(info.name, info.subUrl)
    }

    fun forgetSession() {
        viewModelScope.launch { settings.saveAccountToken(null) }
    }

    private fun launchAuth(onSuccess: () -> Unit, block: suspend () -> Unit) {
        if (loading) return
        loading = true
        error = null

        viewModelScope.launch {
            try {
                block()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: SubscriptionException) {
                error = e.toUiMessage()
            } catch (e: Exception) {
                val text = e.message
                error = if (text.isNullOrBlank()) {
                    UiMessage(R.string.account_error_unknown)
                } else {
                    UiMessage(R.string.account_error_text, listOf(text))
                }
            } finally {
                loading = false
            }
        }
    }

    private fun SubscriptionException.toUiMessage(): UiMessage = when (kind) {
        Kind.InvalidUrl -> UiMessage(R.string.sub_error_invalid_url)
        Kind.Duplicate -> UiMessage(R.string.sub_error_duplicate)
        Kind.Network -> UiMessage(R.string.sub_error_network)
        Kind.Http -> UiMessage(R.string.sub_error_http, listOf(detail.orEmpty()))
        Kind.TooLarge -> UiMessage(R.string.sub_error_too_large)
        Kind.Empty -> UiMessage(R.string.sub_error_empty)
    }
}