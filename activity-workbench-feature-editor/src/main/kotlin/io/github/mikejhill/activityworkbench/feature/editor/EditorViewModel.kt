package io.github.mikejhill.activityworkbench.feature.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.mikejhill.activityworkbench.core.application.LaunchIntent
import io.github.mikejhill.activityworkbench.core.application.SavedLaunchStore
import io.github.mikejhill.activityworkbench.core.domain.FailureReason
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import io.github.mikejhill.activityworkbench.core.intent.AmCommand
import io.github.mikejhill.activityworkbench.core.intent.ExtraType
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.IntentUriCodec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

/** The intent editor: build, send, export, import and save intents. */
public class EditorViewModel(
    private val launch: LaunchIntent,
    private val saved: SavedLaunchStore,
    private val clock: Clock,
) : ViewModel() {
    private val formState = MutableStateFlow(EditorForm())
    private val outcomeState = MutableStateFlow<LaunchOutcome?>(null)
    private val sendingState = MutableStateFlow(false)
    private val messageState = MutableStateFlow<String?>(null)
    private val savedState = MutableStateFlow<SavedRef?>(null)
    private var nextExtraId = 0L

    /** The form as typed. */
    public val form: StateFlow<EditorForm> = formState.asStateFlow()

    /** The form built into an intent, or its field errors. */
    public val built: StateFlow<FormResult> =
        formState.map { it.build() }.stateIn(viewModelScope, SharingStarted.Eagerly, EditorForm().build())

    /** Exports of the current intent, or null while the form has errors. */
    public val exports: StateFlow<Exports?> =
        formState
            .map { form ->
                (form.build() as? FormResult.Valid)?.spec?.takeUnless { it.isEmpty }?.let { exportsOf(it, form.mode) }
            }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The last send's outcome. */
    public val outcome: StateFlow<LaunchOutcome?> = outcomeState.asStateFlow()

    /** True while waiting for a launch, such as a start-for-result activity. */
    public val sending: StateFlow<Boolean> = sendingState.asStateFlow()

    /** A one-off message to show, cleared by [messageShown]. */
    public val message: StateFlow<String?> = messageState.asStateFlow()

    /** The saved launch being edited, if the form came from one. */
    public val savedRef: StateFlow<SavedRef?> = savedState.asStateFlow()

    /** Replaces the form with [spec] sent as [mode]. */
    public fun load(
        spec: IntentSpec,
        mode: LaunchMode,
        saved: SavedRef? = null,
    ) {
        formState.value = EditorForm.from(spec, mode, nextExtraId)
        nextExtraId += spec.extras.size
        savedState.value = saved
        outcomeState.value = null
    }

    /** Applies [change] to the form. */
    public fun update(change: (EditorForm) -> EditorForm) {
        formState.update(change)
    }

    /** Adds an empty string extra. */
    public fun addExtra() {
        formState.update { it.copy(extras = it.extras + ExtraField(nextExtraId++, "", ExtraType.STRING, "")) }
    }

    /** Applies [change] to the extra with [id]. */
    public fun updateExtra(
        id: Long,
        change: (ExtraField) -> ExtraField,
    ) {
        formState.update { form -> form.copy(extras = form.extras.map { if (it.id == id) change(it) else it }) }
    }

    /** Removes the extra with [id]. */
    public fun removeExtra(id: Long) {
        formState.update { form -> form.copy(extras = form.extras.filterNot { it.id == id }) }
    }

    /** Empties the form. */
    public fun clear() {
        formState.value = EditorForm(mode = formState.value.mode)
        savedState.value = null
        outcomeState.value = null
    }

    /** Sends the intent. */
    public fun send() {
        val form = formState.value
        val built = form.build()
        if (built !is FormResult.Valid) {
            outcomeState.value = LaunchOutcome.Failed(FailureReason.INVALID, "Fix the highlighted fields first.")
            return
        }
        viewModelScope.launch {
            sendingState.value = true
            try {
                val ref = savedState.value
                outcomeState.value = launch(built.spec, form.mode, ref?.name ?: built.spec.summary(), ref?.id)
            } finally {
                sendingState.value = false
            }
        }
    }

    /** Imports pasted text; returns an error message, or null on success. */
    public fun import(text: String): String? =
        try {
            val imported = IntentImport.parse(text)
            load(imported.spec, imported.mode ?: formState.value.mode)
            if (imported.warnings.isNotEmpty()) messageState.value = imported.warnings.joinToString(" ")
            null
        } catch (e: IllegalArgumentException) {
            e.message ?: "Could not read that text."
        }

    /** Saves the intent as a launch named [name], updating the one being edited if any. */
    public fun save(
        name: String,
        tags: List<String>,
        favourite: Boolean,
    ) {
        val built = formState.value.build() as? FormResult.Valid ?: return
        val mode = formState.value.mode
        viewModelScope.launch {
            val existing = savedState.value?.let { saved.get(it.id) }
            val launch =
                (existing ?: newLaunch(name, built.spec, mode)).copy(
                    name = name.trim(),
                    intent = built.spec,
                    mode = mode,
                    tags = tags,
                    favourite = favourite,
                    iconPackage = built.spec.component?.packageName ?: built.spec.packageName,
                )
            val id = saved.save(launch)
            savedState.value = SavedRef(id, launch.name)
            messageState.value = "Saved \"${launch.name}\"."
        }
    }

    /** Marks the current message as shown. */
    public fun messageShown() {
        messageState.value = null
    }

    private fun newLaunch(
        name: String,
        spec: IntentSpec,
        mode: LaunchMode,
    ) = SavedLaunch(
        id = SavedLaunch.NEW_ID,
        name = name.trim(),
        intent = spec,
        mode = mode,
        iconPackage = null,
        tags = emptyList(),
        favourite = false,
        createdAt = clock.instant(),
        lastLaunchedAt = null,
        launchCount = 0,
    )

    /** Shared helpers. */
    public companion object {
        /** The export forms of [spec] sent as [mode]. */
        public fun exportsOf(
            spec: IntentSpec,
            mode: LaunchMode,
        ): Exports {
            val uri = IntentUriCodec.encode(spec)
            val am = AmCommand.render(spec, mode)
            return Exports(uri.uri, uri.omitted, am.adbCommand, am.omitted)
        }
    }
}

/** The saved launch the editor is working on. */
public data class SavedRef(
    val id: Long,
    val name: String,
)

/** The current intent as an intent URI and an `adb` command, with what each form could not carry. */
public data class Exports(
    val intentUri: String,
    val uriOmitted: List<String>,
    val adbCommand: String,
    val adbOmitted: List<String>,
)
