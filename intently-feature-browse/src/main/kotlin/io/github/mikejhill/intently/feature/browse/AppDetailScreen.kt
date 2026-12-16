package io.github.mikejhill.activityworkbench.feature.browse

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.AppPackage
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind
import io.github.mikejhill.activityworkbench.core.domain.LaunchOutcome
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import io.github.mikejhill.activityworkbench.feature.common.AppIcon
import io.github.mikejhill.activityworkbench.feature.common.ComponentBadges
import io.github.mikejhill.activityworkbench.feature.common.OutcomeCard
import io.github.mikejhill.activityworkbench.feature.common.rememberCopyText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** One app's metadata and components, bound to [viewModel]. */
@Composable
public fun AppDetailScreen(
    viewModel: AppDetailViewModel,
    onBack: () -> Unit,
    onEdit: (IntentSpec, LaunchMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val app by viewModel.app.collectAsStateWithLifecycle()
    val components by viewModel.components.collectAsStateWithLifecycle()
    val outcome by viewModel.outcome.collectAsStateWithLifecycle()
    AppDetailContent(
        packageName = viewModel.packageName,
        app = app,
        components = components,
        outcome = outcome,
        actions =
            AppDetailActions(
                onBack = onBack,
                onEdit = onEdit,
                onLaunch = viewModel::launch,
                onSystemInfo = viewModel::openSystemAppInfo,
                onDismissOutcome = viewModel::dismissOutcome,
            ),
        modifier = modifier,
    )
}

/** Everything [AppDetailContent] can ask for. */
public data class AppDetailActions(
    val onBack: () -> Unit,
    val onEdit: (IntentSpec, LaunchMode) -> Unit,
    val onLaunch: (AppComponent) -> Unit,
    val onSystemInfo: () -> Unit,
    val onDismissOutcome: () -> Unit,
)

/** The stateless app detail screen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun AppDetailContent(
    packageName: String,
    app: AppPackage?,
    components: List<AppComponent>,
    outcome: LaunchOutcome?,
    actions: AppDetailActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(app?.label ?: packageName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(
                    onClick = actions.onBack,
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            },
            actions = {
                IconButton(
                    onClick = actions.onSystemInfo,
                ) { Icon(Icons.Filled.Info, contentDescription = "System App Info") }
            },
        )
        outcome?.let {
            OutcomeCard(
                it,
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp).clickable(onClick = actions.onDismissOutcome),
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            item(key = "header") { AppHeader(packageName, app) }
            if (app != null) {
                item(key = "signing") { Signing(app.signingSha256) }
                item(key = "permissions") { Permissions(app.requestedPermissions) }
            }
            ComponentKind.entries.forEach { kind ->
                componentSection(kind, components.filter { it.kind == kind }, actions)
            }
        }
    }
}

@Composable
private fun AppHeader(
    packageName: String,
    app: AppPackage?,
) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIcon(packageName, size = 56.dp)
        Column(Modifier.padding(start = 16.dp)) {
            SelectionContainer { Text(packageName, fontFamily = FontFamily.Monospace) }
            if (app == null) {
                Text("Not indexed yet", style = MaterialTheme.typography.bodySmall)
                return@Column
            }
            Fact("Version", "${app.versionName ?: "?"} (${app.versionCode})")
            Fact("SDK", "Min ${app.minSdk} · Target ${app.targetSdk}")
            Fact("Installer", app.installerPackage ?: if (app.isSystem) "Preinstalled" else "Unknown")
            Fact("Installed", formatTime(app.firstInstallTime))
            Fact("Updated", formatTime(app.lastUpdateTime))
            Fact("Type", (if (app.isSystem) "System" else "User") + if (app.enabled) "" else " · Disabled")
        }
    }
}

@Composable
private fun Fact(
    label: String,
    value: String,
) {
    Row {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(72.dp))
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun Signing(digests: List<String>) {
    val copy = rememberCopyText()
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Signing Certificate SHA-256", style = MaterialTheme.typography.labelLarge)
        if (digests.isEmpty()) Text("Not available", style = MaterialTheme.typography.bodySmall)
        digests.forEach { digest ->
            Text(
                digest,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.clickable { copy("SHA-256", digest) },
            )
        }
    }
}

@Composable
private fun Permissions(permissions: List<String>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(Modifier.clickable { expanded = !expanded }, verticalAlignment = Alignment.CenterVertically) {
            Text("Requested Permissions (${permissions.size})", style = MaterialTheme.typography.labelLarge)
            Icon(
                if (expanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
            )
        }
        if (expanded) {
            SelectionContainer {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    permissions.forEach {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun LazyListScope.componentSection(
    kind: ComponentKind,
    components: List<AppComponent>,
    actions: AppDetailActions,
) {
    if (components.isEmpty()) return
    item(key = "header-$kind") {
        Text(
            "${kind.label}s (${components.size})",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp),
        )
    }
    items(components, key = { "$kind-${it.className}" }) { component ->
        val mode = BrowseViewModel.modeFor(kind)
        ListItem(
            modifier =
                if (mode !=
                    null
                ) {
                    Modifier.combinedClickable(onClick = { actions.onLaunch(component) })
                } else {
                    Modifier
                },
            headlineContent = { Text(component.displayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            supportingContent = {
                Column {
                    Text(
                        component.className,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    component.authority?.let { Text("Authority: $it", style = MaterialTheme.typography.bodySmall) }
                    component.permission?.let {
                        Text(
                            "Permission: $it",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    if (component.actions.isNotEmpty()) {
                        Text("Actions: ${component.actions.joinToString()}", style = MaterialTheme.typography.bodySmall)
                    }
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

private val timeFormat: DateTimeFormatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM)

private fun formatTime(epochMillis: Long): String =
    if (epochMillis <=
        0
    ) {
        "Unknown"
    } else {
        timeFormat.format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
    }
