package io.github.mikejhill.activityworkbench.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.mikejhill.activityworkbench.core.application.LaunchHistory
import io.github.mikejhill.activityworkbench.core.application.LaunchIntent
import io.github.mikejhill.activityworkbench.core.application.SavedLaunchStore
import io.github.mikejhill.activityworkbench.core.application.ShortcutPublisher
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.domain.LaunchRecord
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Saved launches and the launch history. */
public class SavedViewModel(
    private val saved: SavedLaunchStore,
    private val history: LaunchHistory,
    private val launch: LaunchIntent,
    private val shortcuts: ShortcutPublisher,
) : ViewModel() {
    private val filterState = MutableStateFlow("")
    private val outcomeState = MutableStateFlow<LaunchOutcome?>(null)
    private val messageState = MutableStateFlow<String?>(null)

    /** Text that filters saved launches by name or tag. */
    public val filter: StateFlow<String> = filterState.asStateFlow()

    /** Saved launches matching [filter], favourites first. */
    public val launches: StateFlow<List<SavedLaunch>> =
        combine(saved.all(), filterState) { all, filter -> all.filter { matches(it, filter) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    /** The most recent launches. */
    public val recent: StateFlow<List<LaunchRecord>> =
        history.recent(RECENT_LIMIT).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_MS), emptyList())

    /** The last launch outcome. */
    public val outcome: StateFlow<LaunchOutcome?> = outcomeState.asStateFlow()

    /** A one-off message, cleared by [messageShown]. */
    public val message: StateFlow<String?> = messageState.asStateFlow()

    /** True when the launcher can pin shortcuts. */
    public val canPin: Boolean get() = shortcuts.isSupported()

    /** Sets the filter text. */
    public fun setFilter(text: String) {
        filterState.value = text
    }

    /** Runs a saved launch. */
    public fun launch(item: SavedLaunch) {
        viewModelScope.launch { outcomeState.value = launch.saved(item.id) }
    }

    /** Re-sends a history entry. */
    public fun relaunch(record: LaunchRecord) {
        viewModelScope.launch { outcomeState.value = launch(record.intent, record.mode, record.label) }
    }

    /** Flips the favourite flag. */
    public fun toggleFavourite(item: SavedLaunch) {
        viewModelScope.launch { saved.save(item.copy(favourite = !item.favourite)) }
    }

    /** Deletes a saved launch. Pinned shortcuts to it stop working. */
    public fun delete(item: SavedLaunch) {
        viewModelScope.launch {
            saved.delete(item.id)
            messageState.value = "Deleted \"${item.name}\"."
        }
    }

    /** Asks the launcher to pin a shortcut to [item]. */
    public fun pin(item: SavedLaunch) {
        viewModelScope.launch {
            val shown = shortcuts.requestPin(item)
            if (!shown) messageState.value = "This launcher does not accept pinned shortcuts."
        }
    }

    /** Clears the launch history. */
    public fun clearHistory() {
        viewModelScope.launch { history.clear() }
    }

    /** Clears the outcome banner. */
    public fun dismissOutcome() {
        outcomeState.value = null
    }

    /** Marks the message as shown. */
    public fun messageShown() {
        messageState.value = null
    }

    private companion object {
        const val STOP_MS = 5_000L
        const val RECENT_LIMIT = 100

        fun matches(
            item: SavedLaunch,
            filter: String,
        ): Boolean {
            val text = filter.trim()
            return text.isEmpty() || item.name.contains(text, ignoreCase = true) ||
                item.tags.any { it.contains(text, ignoreCase = true) }
        }
    }
}
