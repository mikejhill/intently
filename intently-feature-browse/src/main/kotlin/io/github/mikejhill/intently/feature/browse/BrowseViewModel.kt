package io.github.mikejhill.activityworkbench.feature.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.mikejhill.activityworkbench.core.application.ComponentIndex
import io.github.mikejhill.activityworkbench.core.application.LaunchIntent
import io.github.mikejhill.activityworkbench.core.application.RefreshIndex
import io.github.mikejhill.activityworkbench.core.application.SearchResults
import io.github.mikejhill.activityworkbench.core.application.SearchWorkbench
import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueEntry
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppScope
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind
import io.github.mikejhill.activityworkbench.core.domain.ComponentQuery
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Search across indexed components and the catalogue, and launch from the results. */
public class BrowseViewModel(
    private val search: SearchWorkbench,
    index: ComponentIndex,
    private val refresh: RefreshIndex,
    private val launch: LaunchIntent,
) : ViewModel() {
    private val queryState = MutableStateFlow(ComponentQuery())
    private val refreshing = MutableStateFlow(false)
    private val lastOutcome = MutableStateFlow<LaunchOutcome?>(null)

    /** The current search. */
    public val query: StateFlow<ComponentQuery> = queryState.asStateFlow()

    /** True while the index refreshes. */
    public val isRefreshing: StateFlow<Boolean> = refreshing.asStateFlow()

    /** The most recent launch outcome, shown until dismissed. */
    public val outcome: StateFlow<LaunchOutcome?> = lastOutcome.asStateFlow()

    /** Indexed package count, to show progress and the empty state. */
    public val packageCount: StateFlow<Int> =
        index.packageCount().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_MS),
            0,
        )

    /** Results for [query]. */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    public val results: StateFlow<SearchResults> =
        queryState
            .debounce(DEBOUNCE_MS)
            .flatMapLatest { search(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), SearchResults(emptyList(), emptyList()))

    /** Sets the search text. */
    public fun setText(text: String) {
        queryState.update { it.copy(text = text) }
    }

    /** Searches only components of [kind]. */
    public fun setKind(kind: ComponentKind) {
        queryState.update { it.copy(kinds = setOf(kind)) }
    }

    /** Toggles the exported-only filter. */
    public fun setExportedOnly(value: Boolean) {
        queryState.update { it.copy(exportedOnly = value) }
    }

    /** Toggles the launcher-entries-only filter. */
    public fun setLauncherOnly(value: Boolean) {
        queryState.update { it.copy(launcherOnly = value) }
    }

    /** Limits results to user apps, system apps or all. */
    public fun setScope(scope: AppScope) {
        queryState.update { it.copy(scope = scope) }
    }

    /** Rescans changed packages. */
    public fun refreshIndex() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            try {
                refresh()
            } finally {
                refreshing.value = false
            }
        }
    }

    /** Starts [component] the way its kind is started. Providers cannot be launched. */
    public fun launch(component: AppComponent) {
        val mode = modeFor(component.kind) ?: return
        viewModelScope.launch {
            lastOutcome.value = launch(IntentSpec(component = component.component), mode, component.displayLabel)
        }
    }

    /** Sends [entry]'s intent. Entries meant for a result go through the editor instead. */
    public fun launch(entry: CatalogueEntry) {
        viewModelScope.launch {
            val mode = if (entry.mode == LaunchMode.START_ACTIVITY_FOR_RESULT) LaunchMode.START_ACTIVITY else entry.mode
            lastOutcome.value = launch(entry.toIntentSpec(), mode, entry.label)
        }
    }

    /** Clears the outcome banner. */
    public fun dismissOutcome() {
        lastOutcome.value = null
    }

    /** Shared helpers. */
    public companion object {
        private const val DEBOUNCE_MS = 150L
        private const val STOP_MS = 5_000L

        /** How a component of [kind] is started, or null for providers. */
        public fun modeFor(kind: ComponentKind): LaunchMode? =
            when (kind) {
                ComponentKind.ACTIVITY -> LaunchMode.START_ACTIVITY
                ComponentKind.SERVICE -> LaunchMode.START_SERVICE
                ComponentKind.RECEIVER -> LaunchMode.SEND_BROADCAST
                ComponentKind.PROVIDER -> null
            }
    }
}
