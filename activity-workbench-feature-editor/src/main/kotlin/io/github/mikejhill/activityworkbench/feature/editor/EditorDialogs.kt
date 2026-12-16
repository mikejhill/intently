package io.github.mikejhill.activityworkbench.feature.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.mikejhill.activityworkbench.core.intent.IntentFlag
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode

/** Asks for text to import; [onImport] returns an error message or null. */
@Composable
internal fun ImportDialog(
    onImport: (String) -> String?,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Intent") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    error = null
                },
                label = { Text("Intent URI, adb command or JSON") },
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
            )
        },
        confirmButton = {
            TextButton(onClick = {
                error = onImport(text)
                if (error == null) onDismiss()
            }) { Text("Import") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Asks for a saved launch's name, tags and favourite flag. */
@Composable
internal fun SaveDialog(
    initialName: String,
    onSave: (name: String, tags: List<String>, favourite: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var tags by rememberSaveable { mutableStateOf("") }
    var favourite by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Launch") },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags, comma-separated") },
                    singleLine = true,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = favourite, onCheckedChange = { favourite = it })
                    Text("Favourite")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name, tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }, favourite) },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Toggles the named flags that apply to [mode]; unnamed bits are kept. */
@Composable
internal fun FlagsDialog(
    flags: Int,
    mode: LaunchMode,
    onChange: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Intent Flags") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("0x${Integer.toHexString(flags)}", fontFamily = FontFamily.Monospace)
                IntentFlag.entries.filter { it.appliesTo(mode) }.forEach { flag ->
                    val set = flags and flag.value == flag.value
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = set,
                            onCheckedChange = { on ->
                                onChange(
                                    if (on) {
                                        flags or flag.value
                                    } else {
                                        flags and
                                            flag.value.inv()
                                    },
                                )
                            },
                        )
                        Text(flag.constantName.removePrefix("FLAG_"), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } },
    )
}
