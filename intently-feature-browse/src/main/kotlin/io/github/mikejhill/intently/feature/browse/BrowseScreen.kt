package io.github.mikejhill.activityworkbench.feature.browse

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mikejhill.activityworkbench.core.application.SearchResults
import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueEntry
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppScope
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind
import io.github.mikejhill.activityworkbench.core.domain.ComponentQuery
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import io.github.mikejhill.activityworkbench.feature.common.AppIcon
import io.github.mikejhill.activityworkbench.feature.common.Badge
import io.github.mikejhill.activityworkbench.feature.common.BadgeTone
import io.github.mikejhill.activityworkbench.feature.common.ComponentBadges
import io.github.mikejhill.activityworkbench.feature.common.OutcomeCard

/** The search screen, bound to [viewModel]. */
@Composable
public fun BrowseScreen(
    viewModel: BrowseViewModel,
    onOpenApp: (packageName: String) -> Unit,
    onEdit: (IntentSpec, LaunchMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val refreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val packageCount by viewModel.packageCount.collectAsStateWithLifecycle()
    val outcome by viewModel.outcome.collectAsStateWithLifecycle()
    BrowseContent(
        state = BrowseState(query, results, refreshing, packageCount, outcome),
        actions =
            BrowseActions(
                onText = viewModel::setText,
                onKind = viewModel::setKind,
                onExportedOnly = viewModel::setExportedOnly,
                onLauncherOnly = viewModel::setLauncherOnly,
                onScope = viewModel::setScope,
                onRefresh = viewModel::refreshIndex,
                onLaunchComponent = viewModel::launch,
                onLaunchEntry = { entry ->
                    if (entry.mode == LaunchMode.START_ACTIVITY_FOR_RESULT) {
                        onEdit(entry.toIntentSpec(), entry.mode)
                    } else {
                        viewModel.launch(entry)
                    }
                },
                onOpenApp = onOpenApp,
                onEdit = onEdit,
                onDismissOutcome = viewModel::dismissOutcome,
            ),
        modifier = modifier,
    )
}

/** Everything [BrowseContent] shows. */
public data class BrowseState(
    val query: ComponentQuery,
    val results: SearchResults,
    val refreshing: Boolean,
    val packageCount: Int,
    val outcome: LaunchOutcome?,
)

/** Everything [BrowseContent] can ask for. */
public data class BrowseActions(
    val onText: (String) -> Unit,
    val onKind: (ComponentKind) -> Unit,
    val onExportedOnly: (Boolean) -> Unit,
    val onLauncherOnly: (Boolean) -> Unit,
    val onScope: (AppScope) -> Unit,
    val onRefresh: () -> Unit,
    val onLaunchComponent: (AppComponent) -> Unit,
    val onLaunchEntry: (CatalogueEntry) -> Unit,
    val onOpenApp: (String) -> Unit,
    val onEdit: (IntentSpec, LaunchMode) -> Unit,
    val onDismissOutcome: () -> Unit,
)

/** The stateless search screen. */
@Composable
public fun BrowseContent(
    state: BrowseState,
    actions: BrowseActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        SearchBarRow(state, actions)
        Filters(state.query, actions)
        if (state.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
        state.outcome?.let {
            OutcomeCard(
                it,
                Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable(onClick = actions.onDismissOutcome),
            )
        }
        if (state.packageCount == 0) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Text("Indexing installed apps…", Modifier.padding(top = 16.dp))
            }
        } else {
            ResultsList(state.results, actions)
        }
    }
}

@Composable
private fun SearchBarRow(
    state: BrowseState,
    actions: BrowseActions,
) {
    Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = state.query.text,
            onValueChange = actions.onText,
            modifier = Modifier.weight(1f),
            singleLine = true,
            placeholder = { Text("App, activity, class or action") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = {
                if (state.query.text.isNotEmpty()) {
                    IconButton(
                        onClick = { actions.onText("") },
                    ) { Icon(Icons.Filled.Clear, contentDescription = "Clear Search") }
                }
            },
        )
        IconButton(onClick = actions.onRefresh, enabled = !state.refreshing) {
            Icon(Icons.Filled.Refresh, contentDescription = "Refresh Index")
        }
    }
}

@Composable
private fun Filters(
    query: ComponentQuery,
    actions: BrowseActions,
) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ComponentKind.entries.forEach { kind ->
            FilterChip(
                selected = kind in query.kinds,
                onClick = { actions.onKind(kind) },
                label = { Text(kind.label + "s") },
            )
        }
        FilterChip(query.exportedOnly, { actions.onExportedOnly(!query.exportedOnly) }, { Text("Exported") })
        FilterChip(query.launcherOnly, { actions.onLauncherOnly(!query.launcherOnly) }, { Text("Launcher") })
        AppScope.entries.forEach { scope ->
            FilterChip(query.scope == scope, { actions.onScope(scope) }, { Text(scope.label) })
        }
    }
}

@Composable
private fun ResultsList(
    results: SearchResults,
    actions: BrowseActions,
) {
    LazyColumn(Modifier.fillMaxSize()) {
        if (results.catalogue.isNotEmpty()) {
            item(key = "catalogue-header") { SectionHeader("Catalogue (${results.catalogue.size})") }
            items(results.catalogue, key = { "catalogue-${it.id}" }) { entry ->
                CatalogueRow(entry, actions)
            }
        }
        item(key = "components-header") {
            SectionHeader("Components (${results.components.size}) · Tap to Launch, Hold for App")
        }
        items(results.components, key = { "${it.kind}-${it.packageName}/${it.className}" }) { component ->
            SearchComponentRow(component, actions)
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SearchComponentRow(
    component: AppComponent,
    actions: BrowseActions,
) {
    val mode = BrowseViewModel.modeFor(component.kind)
    Column {
        ListItem(
            modifier =
                Modifier.combinedClickable(
                    onClick = {
                        if (mode !=
                            null
                        ) {
                            actions.onLaunchComponent(component)
                        } else {
                            actions.onOpenApp(component.packageName)
                        }
                    },
                    onLongClick = { actions.onOpenApp(component.packageName) },
                ),
            leadingContent = { AppIcon(component.packageName) },
            headlineContent = { Text(component.displayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
                Column {
                    Text(component.appLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        component.className,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    ComponentBadges(component)
                }
            },
            trailingContent = {
                if (mode != null) {
                    IconButton(onClick = { actions.onEdit(IntentSpec(component = component.component), mode) }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Open in Editor")
                    }
                }
            },
        )
        HorizontalDivider()
    }
}

@Composable
private fun CatalogueRow(
    entry: CatalogueEntry,
    actions: BrowseActions,
) {
    Column {
        ListItem(
            modifier = Modifier.clickable { actions.onLaunchEntry(entry) },
            headlineContent = { Text(entry.label) },
            supportingContent = {
                Column {
                    Text(
                        entry.action ?: entry.component?.flattenToShortString().orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    entry.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Badge("Catalogue")
                        if (entry.verified) Badge("Verified", tone = BadgeTone.GOOD) else Badge("Unverified")
                        if (entry.mode == LaunchMode.START_ACTIVITY_FOR_RESULT) Badge("For Result")
                        if (entry.extras.any { it.required }) Badge("Needs Extras", tone = BadgeTone.WARNING)
                    }
                }
            },
            trailingContent = {
                IconButton(onClick = { actions.onEdit(entry.toIntentSpec(), entry.mode) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Open in Editor")
                }
            },
        )
        HorizontalDivider()
    }
}
