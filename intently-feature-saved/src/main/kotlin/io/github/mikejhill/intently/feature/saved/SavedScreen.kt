package io.github.mikejhill.activityworkbench.feature.saved

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.domain.LaunchRecord
import io.github.mikejhill.activityworkbench.core.domain.SavedLaunch
import io.github.mikejhill.activityworkbench.feature.common.AppIcon
import io.github.mikejhill.activityworkbench.feature.common.Badge
import io.github.mikejhill.activityworkbench.feature.common.BadgeTone
import io.github.mikejhill.activityworkbench.feature.common.OutcomeCard
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Saved launches and recent launches, bound to [viewModel]. */
@Composable
public fun SavedScreen(
    viewModel: SavedViewModel,
    onEdit: (SavedLaunch) -> Unit,
    onEditRecord: (LaunchRecord) -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val launches by viewModel.launches.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val outcome by viewModel.outcome.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val currentOnMessage by rememberUpdatedState(onMessage)
    LaunchedEffect(message) {
        message?.let {
            currentOnMessage(it)
            viewModel.messageShown()
        }
    }
    SavedContent(
        state = SavedState(launches, recent, filter, outcome, viewModel.canPin),
        actions =
            SavedActions(
                onFilter = viewModel::setFilter,
                onLaunch = viewModel::launch,
                onRelaunch = viewModel::relaunch,
                onEdit = onEdit,
                onEditRecord = onEditRecord,
                onFavourite = viewModel::toggleFavourite,
                onPin = viewModel::pin,
                onDelete = viewModel::delete,
                onClearHistory = viewModel::clearHistory,
                onDismissOutcome = viewModel::dismissOutcome,
            ),
        modifier = modifier,
    )
}

/** Everything [SavedContent] shows. */
public data class SavedState(
    val launches: List<SavedLaunch>,
    val recent: List<LaunchRecord>,
    val filter: String,
    val outcome: LaunchOutcome?,
    val canPin: Boolean,
)

/** Everything [SavedContent] can ask for. */
public data class SavedActions(
    val onFilter: (String) -> Unit,
    val onLaunch: (SavedLaunch) -> Unit,
    val onRelaunch: (LaunchRecord) -> Unit,
    val onEdit: (SavedLaunch) -> Unit,
    val onEditRecord: (LaunchRecord) -> Unit,
    val onFavourite: (SavedLaunch) -> Unit,
    val onPin: (SavedLaunch) -> Unit,
    val onDelete: (SavedLaunch) -> Unit,
    val onClearHistory: () -> Unit,
    val onDismissOutcome: () -> Unit,
)

/** The stateless saved and recent screen. */
@Composable
public fun SavedContent(
    state: SavedState,
    actions: SavedActions,
    modifier: Modifier = Modifier,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Saved (${state.launches.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Recent") })
        }
        state.outcome?.let {
            OutcomeCard(
                it,
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = actions.onDismissOutcome),
            )
        }
        if (tab == 0) SavedList(state, actions) else RecentList(state.recent, actions)
    }
}

@Composable
private fun SavedList(
    state: SavedState,
    actions: SavedActions,
) {
    Column {
        OutlinedTextField(
            value = state.filter,
            onValueChange = actions.onFilter,
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            placeholder = { Text("Filter by name or tag") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        )
        if (state.launches.isEmpty()) {
            Text(
                "Nothing saved yet. Build an intent in the Editor and tap Save.",
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LazyColumn {
            items(state.launches, key = { it.id }) { item -> SavedRow(item, state.canPin, actions) }
        }
    }
}

@Composable
private fun SavedRow(
    item: SavedLaunch,
    canPin: Boolean,
    actions: SavedActions,
) {
    var menu by rememberSaveable { mutableStateOf(false) }
    Column {
        ListItem(
            modifier = Modifier.clickable { actions.onLaunch(item) },
            leadingContent = { AppIcon(item.iconPackage) },
            headlineContent = { Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
                Column {
                    Text(
                        item.intent.summary(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Badge(item.mode.label)
                        item.tags.forEach { Badge(it, tone = BadgeTone.GOOD) }
                        if (item.launchCount > 0) Badge("${item.launchCount}×")
                    }
                }
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { actions.onFavourite(item) }) {
                        Icon(
                            if (item.favourite) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = if (item.favourite) "Remove Favourite" else "Add Favourite",
                        )
                    }
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "More") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Edit") },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                            onClick = {
                                menu = false
                                actions.onEdit(item)
                            },
                        )
                        if (canPin) {
                            DropdownMenuItem(
                                text = { Text("Pin to Home Screen") },
                                leadingIcon = { Icon(Icons.Filled.Home, contentDescription = null) },
                                onClick = {
                                    menu = false
                                    actions.onPin(item)
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Delete") },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = {
                                menu = false
                                actions.onDelete(item)
                            },
                        )
                    }
                }
            },
        )
        HorizontalDivider()
    }
}

@Composable
private fun RecentList(
    recent: List<LaunchRecord>,
    actions: SavedActions,
) {
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = actions.onClearHistory, enabled = recent.isNotEmpty()) { Text("Clear History") }
        }
        LazyColumn {
            items(recent, key = { it.id }) { record ->
                ListItem(
                    modifier = Modifier.clickable { actions.onRelaunch(record) },
                    leadingContent = { AppIcon(record.intent.component?.packageName ?: record.intent.packageName) },
                    headlineContent = { Text(record.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    supportingContent = {
                        Column {
                            Text(
                                timeFormat.format(record.launchedAt.atZone(ZoneId.systemDefault())),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Badge(record.outcome, tone = if (record.succeeded) BadgeTone.GOOD else BadgeTone.WARNING)
                        }
                    },
                    trailingContent = {
                        IconButton(onClick = { actions.onEditRecord(record) }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Open in Editor")
                        }
                    },
                )
                HorizontalDivider()
            }
        }
    }
}

private val timeFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)
