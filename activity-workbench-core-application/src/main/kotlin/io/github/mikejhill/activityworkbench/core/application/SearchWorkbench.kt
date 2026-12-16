package io.github.mikejhill.activityworkbench.core.application

import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueEntry
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind
import io.github.mikejhill.activityworkbench.core.domain.ComponentQuery
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow

/** Searches indexed components and the catalogue together. */
public class SearchWorkbench(
    private val index: ComponentIndex,
    private val catalogue: CatalogueSource,
    private val device: DeviceProfile,
) {
    /** Results for [query]. Catalogue entries are included only when activities are searched. */
    public operator fun invoke(query: ComponentQuery): Flow<SearchResults> {
        val catalogueMatches =
            flow {
                val entries =
                    if (ComponentKind.ACTIVITY in query.kinds && !query.launcherOnly) {
                        catalogue.entries().filter {
                            it.appliesTo(device.sdk, device.manufacturer) &&
                                matches(it, query.text)
                        }
                    } else {
                        emptyList()
                    }
                emit(entries)
            }
        return combine(index.search(query), catalogueMatches) { components, entries ->
            SearchResults(components, entries)
        }
    }

    /** Every catalogue entry for this device, for browsing without a query. */
    public suspend fun catalogueForDevice(): List<CatalogueEntry> =
        catalogue.entries().filter { it.appliesTo(device.sdk, device.manufacturer) }

    /** Shared matching rules. */
    public companion object {
        /** True when every word of [text] appears in the entry's label, id, action, component, tags or description. */
        public fun matches(
            entry: CatalogueEntry,
            text: String,
        ): Boolean {
            val words =
                text
                    .trim()
                    .lowercase()
                    .split(Regex("\\s+"))
                    .filter { it.isNotEmpty() }
            if (words.isEmpty()) return true
            val haystack =
                listOfNotNull(
                    entry.label,
                    entry.id,
                    entry.action,
                    entry.component?.flattenToShortString(),
                    entry.description,
                    entry.tags.joinToString(" "),
                ).joinToString(" ").lowercase()
            return words.all { it in haystack }
        }
    }
}

/** Search results: indexed components and matching catalogue entries. */
public data class SearchResults(
    val components: List<AppComponent>,
    val catalogue: List<CatalogueEntry>,
)
