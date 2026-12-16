package io.github.mikejhill.activityworkbench.feature.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.mikejhill.activityworkbench.core.application.ComponentIndex
import io.github.mikejhill.activityworkbench.core.application.LaunchIntent
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppPackage
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** One app's metadata and components. */
public class AppDetailViewModel(
    public val packageName: String,
    index: ComponentIndex,
    private val launch: LaunchIntent,
) : ViewModel() {
    private val lastOutcome = MutableStateFlow<LaunchOutcome?>(null)

    /** The app, or null while loading or when it is not indexed. */
    public val app: StateFlow<AppPackage?> =
        index.app(packageName).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), null)

    /** The app's components. */
    public val components: StateFlow<List<AppComponent>> =
        index.components(packageName).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    /** The most recent launch outcome. */
    public val outcome: StateFlow<LaunchOutcome?> = lastOutcome.asStateFlow()

    /** Starts [component]. */
    public fun launch(component: AppComponent) {
        val mode = BrowseViewModel.modeFor(component.kind) ?: return
        viewModelScope.launch {
            lastOutcome.value = launch(IntentSpec(component = component.component), mode, component.displayLabel)
        }
    }

    /** Opens the system App Info page for this app. */
    public fun openSystemAppInfo() {
        viewModelScope.launch {
            val spec =
                IntentSpec(action = "android.settings.APPLICATION_DETAILS_SETTINGS", data = "package:$packageName")
            lastOutcome.value = launch(spec, LaunchMode.START_ACTIVITY, "App Info")
        }
    }

    /** Clears the outcome banner. */
    public fun dismissOutcome() {
        lastOutcome.value = null
    }

    private companion object {
        const val STOP_MS = 5_000L
    }
}
