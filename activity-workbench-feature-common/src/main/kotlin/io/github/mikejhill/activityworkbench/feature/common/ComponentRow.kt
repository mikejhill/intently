package io.github.mikejhill.activityworkbench.feature.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mikejhill.activityworkbench.core.domain.AppComponent
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind

/** One indexed component: label, class, app, and badges for exported, launcher and permission. */
@Composable
public fun ComponentRow(
    component: AppComponent,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
    showApp: Boolean = true,
) {
    ListItem(
        modifier = modifier,
        leadingContent = { if (showApp) AppIcon(component.packageName) },
        headlineContent = { Text(component.displayLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = {
            androidx.compose.foundation.layout.Column {
                Text(shortClass(component), maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (showApp) Text(component.appLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                ComponentBadges(component)
            }
        },
        trailingContent = {
            if (component.kind != ComponentKind.PROVIDER) {
                IconButton(onClick = onEdit) { Icon(Icons.Filled.Edit, contentDescription = "Open in Editor") }
            }
        },
    )
}

/** The badges describing a component's accessibility from other apps. */
@Composable
public fun ComponentBadges(
    component: AppComponent,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (component.kind != ComponentKind.ACTIVITY) Badge(component.kind.label)
        if (component.exported) Badge("Exported", tone = BadgeTone.GOOD) else Badge("Private")
        if (component.isLauncherEntry) Badge("Launcher", tone = BadgeTone.GOOD)
        if (!component.enabled) Badge("Disabled", tone = BadgeTone.WARNING)
        component.permission?.let { Badge("Needs ${it.substringAfterLast('.')}", tone = BadgeTone.WARNING) }
        component.actions.take(MAX_ACTION_BADGES).forEach { Badge(it.substringAfterLast('.')) }
    }
}

private fun shortClass(component: AppComponent): String =
    if (component.className.startsWith(component.packageName + ".")) {
        component.className.substring(component.packageName.length)
    } else {
        component.className
    }

private const val MAX_ACTION_BADGES = 3
