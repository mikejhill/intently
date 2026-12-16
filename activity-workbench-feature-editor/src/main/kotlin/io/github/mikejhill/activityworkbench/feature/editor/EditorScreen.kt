package io.github.mikejhill.activityworkbench.feature.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.intent.ExtraType
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import io.github.mikejhill.activityworkbench.feature.common.OutcomeCard
import io.github.mikejhill.activityworkbench.feature.common.rememberCopyText

/** The intent editor, bound to [viewModel]. [onMessage] shows a transient message. */
@Composable
public fun EditorScreen(
    viewModel: EditorViewModel,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val built by viewModel.built.collectAsStateWithLifecycle()
    val exports by viewModel.exports.collectAsStateWithLifecycle()
    val outcome by viewModel.outcome.collectAsStateWithLifecycle()
    val sending by viewModel.sending.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val savedRef by viewModel.savedRef.collectAsStateWithLifecycle()
    var showImport by rememberSaveable { mutableStateOf(false) }
    var showSave by rememberSaveable { mutableStateOf(false) }
    var showFlags by rememberSaveable { mutableStateOf(false) }

    val currentOnMessage by rememberUpdatedState(onMessage)
    LaunchedEffect(message) {
        message?.let {
            currentOnMessage(it)
            viewModel.messageShown()
        }
    }

    EditorContent(
        state = EditorState(form, built, exports, outcome, sending, savedRef),
        actions =
            EditorActions(
                onUpdate = viewModel::update,
                onAddExtra = viewModel::addExtra,
                onUpdateExtra = viewModel::updateExtra,
                onRemoveExtra = viewModel::removeExtra,
                onSend = viewModel::send,
                onClear = viewModel::clear,
                onImport = { showImport = true },
                onSave = { showSave = true },
                onFlags = { showFlags = true },
                onCopy = onMessage,
            ),
        modifier = modifier,
    )

    if (showImport) {
        ImportDialog(onImport = viewModel::import, onDismiss = { showImport = false })
    }
    if (showSave) {
        SaveDialog(
            initialName = savedRef?.name ?: (built as? FormResult.Valid)?.spec?.summary().orEmpty(),
            onSave = { name, tags, favourite ->
                viewModel.save(name, tags, favourite)
                showSave = false
            },
            onDismiss = { showSave = false },
        )
    }
    if (showFlags) {
        FlagsDialog(
            flags = form.flags,
            mode = form.mode,
            onChange = { flags -> viewModel.update { it.copy(flags = flags) } },
            onDismiss = { showFlags = false },
        )
    }
}

/** Everything [EditorContent] shows. */
public data class EditorState(
    val form: EditorForm,
    val built: FormResult,
    val exports: Exports?,
    val outcome: LaunchOutcome?,
    val sending: Boolean,
    val savedRef: SavedRef?,
)

/** Everything [EditorContent] can ask for. */
public data class EditorActions(
    val onUpdate: ((EditorForm) -> EditorForm) -> Unit,
    val onAddExtra: () -> Unit,
    val onUpdateExtra: (Long, (ExtraField) -> ExtraField) -> Unit,
    val onRemoveExtra: (Long) -> Unit,
    val onSend: () -> Unit,
    val onClear: () -> Unit,
    val onImport: () -> Unit,
    val onSave: () -> Unit,
    val onFlags: () -> Unit,
    val onCopy: (String) -> Unit,
)

/** The stateless editor. */
@Composable
public fun EditorContent(
    state: EditorState,
    actions: EditorActions,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    val errors = (state.built as? FormResult.Invalid)?.errors.orEmpty()
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.savedRef?.let { Text("Editing \"${it.name}\"", style = MaterialTheme.typography.titleMedium) }
        ModeSelector(form.mode) { mode -> actions.onUpdate { it.copy(mode = mode) } }
        Field("Action", form.action, "android.intent.action.VIEW") { v -> actions.onUpdate { it.copy(action = v) } }
        Field("Data URI", form.data, "https://, content://, package:…") { v -> actions.onUpdate { it.copy(data = v) } }
        Field("MIME Type", form.type, "text/plain") { v -> actions.onUpdate { it.copy(type = v) } }
        Field("Component", form.component, "package/.Class", errors[EditorForm.COMPONENT_FIELD]) { v ->
            actions.onUpdate { it.copy(component = v) }
        }
        Field("Package", form.packageName, "Restrict to one app") { v -> actions.onUpdate { it.copy(packageName = v) } }
        Categories(form.categories) { categories -> actions.onUpdate { it.copy(categories = categories) } }
        OutlinedButton(onClick = actions.onFlags) {
            Text(if (form.flags == 0) "Flags: None" else "Flags: 0x${Integer.toHexString(form.flags)}")
        }
        Extras(form.extras, errors, actions)
        Problems(state.built)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = actions.onSend, enabled = !state.sending) { Text(form.mode.label) }
            OutlinedButton(onClick = actions.onSave, enabled = state.built is FormResult.Valid) { Text("Save") }
            if (state.sending) CircularProgressIndicator()
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = actions.onImport) { Text("Import") }
            TextButton(onClick = actions.onClear) { Text("Clear") }
        }
        state.outcome?.let { OutcomeCard(it) }
        state.exports?.let { ExportCard(it, actions.onCopy) }
    }
}

@Composable
private fun ModeSelector(
    mode: LaunchMode,
    onMode: (LaunchMode) -> Unit,
) {
    val labels =
        mapOf(
            LaunchMode.START_ACTIVITY to "Activity",
            LaunchMode.START_ACTIVITY_FOR_RESULT to "Result",
            LaunchMode.SEND_BROADCAST to "Broadcast",
            LaunchMode.START_SERVICE to "Service",
        )
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        LaunchMode.entries.forEachIndexed { index, entry ->
            SegmentedButton(
                selected = mode == entry,
                onClick = { onMode(entry) },
                shape = SegmentedButtonDefaults.itemShape(index, LaunchMode.entries.size),
            ) { Text(labels.getValue(entry), maxLines = 1) }
        }
    }
}

@Composable
private fun Field(
    label: String,
    value: String,
    placeholder: String,
    error: String? = null,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Categories(
    categories: List<String>,
    onChange: (List<String>) -> Unit,
) {
    var draft by rememberSaveable { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                label = { Text("Category") },
                placeholder = { Text("android.intent.category.DEFAULT") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank() && draft.trim() !in categories) onChange(categories + draft.trim())
                    draft = ""
                },
            ) { Icon(Icons.Filled.Add, contentDescription = "Add Category") }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            categories.forEach { category ->
                InputChip(
                    selected = false,
                    onClick = { onChange(categories - category) },
                    label = { Text(category.substringAfterLast('.')) },
                    trailingIcon = { Icon(Icons.Filled.Close, contentDescription = "Remove $category") },
                )
            }
        }
    }
}

@Composable
private fun Extras(
    extras: List<ExtraField>,
    errors: Map<String, String>,
    actions: EditorActions,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Extras", style = MaterialTheme.typography.titleSmall)
        extras.forEach { field -> ExtraRow(field, errors[EditorForm.extraField(field.id)], actions) }
        OutlinedButton(onClick = actions.onAddExtra) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text("Add Extra")
        }
    }
}

@Composable
private fun ExtraRow(
    field: ExtraField,
    error: String?,
    actions: EditorActions,
) {
    var typeMenu by rememberSaveable { mutableStateOf(false) }
    Card {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = field.key,
                    onValueChange = { v -> actions.onUpdateExtra(field.id) { it.copy(key = v) } },
                    label = { Text("Key") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { typeMenu = true }) { Text(field.type.label) }
                DropdownMenu(expanded = typeMenu, onDismissRequest = { typeMenu = false }) {
                    ExtraType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.label) },
                            onClick = {
                                actions.onUpdateExtra(field.id) { it.copy(type = type) }
                                typeMenu = false
                            },
                        )
                    }
                }
                IconButton(onClick = { actions.onRemoveExtra(field.id) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Remove Extra")
                }
            }
            OutlinedTextField(
                value = field.text,
                onValueChange = { v -> actions.onUpdateExtra(field.id) { it.copy(text = v) } },
                label = { Text(valueLabel(field.type)) },
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

private fun valueLabel(type: ExtraType): String =
    when (type) {
        ExtraType.BOOLEAN -> "Value (true or false)"
        ExtraType.STRING_ARRAY -> "Values, comma-separated (\\, for a comma)"
        ExtraType.URI -> "URI"
        else -> "Value"
    }

@Composable
private fun Problems(built: FormResult) {
    val problems = (built as? FormResult.Valid)?.problems.orEmpty()
    Column {
        problems.forEach {
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ExportCard(
    exports: Exports,
    onCopy: (String) -> Unit,
) {
    val copy = rememberCopyText()
    Card {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Intent URI", style = MaterialTheme.typography.titleSmall)
            Text(exports.intentUri, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            Omitted(exports.uriOmitted, "the intent URI")
            TextButton(onClick = {
                copy("Intent URI", exports.intentUri)
                onCopy("Copied the intent URI.")
            }) { Text("Copy Intent URI") }
            Text("ADB Command", style = MaterialTheme.typography.titleSmall)
            Text(exports.adbCommand, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
            Omitted(exports.adbOmitted, "am")
            TextButton(onClick = {
                copy("ADB command", exports.adbCommand)
                onCopy("Copied the adb command.")
            }) { Text("Copy ADB Command") }
        }
    }
}

@Composable
private fun Omitted(
    keys: List<String>,
    where: String,
) {
    if (keys.isNotEmpty()) {
        Text(
            "Left out (no $where form): ${keys.joinToString()}",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
