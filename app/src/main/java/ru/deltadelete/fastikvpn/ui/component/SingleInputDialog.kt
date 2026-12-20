package ru.deltadelete.fastikvpn.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.deltadelete.fastikvpn.R

@Composable
fun SingleTextInputDialog(
    shown: Boolean,
    value: String,
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    label: @Composable (() -> Unit)? = null,
    onConfirm: (String) -> Boolean = { true },
    onDismiss: () -> Unit = {}
) {
    var innerValue by remember(value) { mutableStateOf(value) }
    if (shown) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = icon,
            title = title,
            text = {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) { focusRequester.requestFocus() }
                TextField(
                    value = innerValue,
                    onValueChange = {
                        innerValue = it
                    },
                    singleLine = true,
                    label = label,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onConfirm(innerValue)) onDismiss()
                    },
                    enabled = value.isNotBlank()
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
fun <T> SingleChoiceDialog(
    shown: Boolean,
    selectedValue: T,
    items: List<T>,
    label: @Composable ((T) -> Unit),
    icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    onConfirm: (T) -> Boolean = { true },
    onDismiss: () -> Unit = {}
) {
    var innerValue by remember(selectedValue) { mutableStateOf(selectedValue) }
    if (shown) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = icon,
            title = title,
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.selectableGroup()
                ) {
                    itemsIndexed(items, key = { index: Int, _: T -> index }) { _, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .selectable(
                                    selected = innerValue == item,
                                    onClick = { innerValue = item },
                                    role = Role.RadioButton,
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = innerValue == item,
                                onClick = null,
                            )
                            Box(modifier = Modifier.padding(start = 16.dp)) {
                                ProvideTextStyle(value = MaterialTheme.typography.bodyLarge) {
                                    label(item)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onConfirm(innerValue)) onDismiss()
                    },
                ) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}