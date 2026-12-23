package ru.deltadelete.fastikvpn.ui.pages.connections

import androidx.annotation.StringRes
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import ru.deltadelete.fastikvpn.data.subscription.ParsedConnection
import ru.deltadelete.fastikvpn.database.entity.Connection
import ru.deltadelete.fastikvpn.ui.pages.routing.FieldError

/**
 * Черновик подключения в форме ручного ввода.
 */
interface ConnectionDraft {
    val name: String

    /** Ключ поля -> ошибка. Пустая мапа = можно сохранять. */
    fun validate(): Map<String, FieldError>

    /** Вызывать только если [validate] вернул пустую мапу. */
    fun build(): ParsedConnection
}

/** Один вид подключения, который умеет вводить форма (например, "VLESS + Reality"). */
interface ConnectionFormSpec {
    val id: String

    @get:StringRes
    val label: Int

    fun newDraft(): ConnectionDraft

    /** Черновик из сохраненного подключения; null - эта форма не умеет его редактировать. */
    fun fromConnection(connection: Connection): ConnectionDraft?

    @Composable
    fun Fields(
        draft: ConnectionDraft,
        errors: Map<String, FieldError>,
        onChange: (ConnectionDraft) -> Unit,
    )
}

object ConnectionForms {
    /**
     * NOTE: Для добавления нового протокола: реализовать [ConnectionFormSpec] (по примеру [VlessRealityForm]) и добавить его в [ConnectionForms.all].
     */
    val all: List<ConnectionFormSpec> = listOf(
        VlessRealityForm,
    )
}

// общие поля форм

@Composable
private fun FieldError.resolveText(): String =
    if (arg == null) stringResource(res) else stringResource(res, arg)

@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: FieldError? = null,
    hint: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1,
) {
    val message = error?.resolveText() ?: hint
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        isError = error != null,
        supportingText = if (message != null) {
            { Text(message) }
        } else null,
        singleLine = singleLine,
        minLines = minLines,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = keyboardType,
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
fun <T> DropdownField(
    label: String,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = optionLabel(selected),
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}