package io.github.mikejhill.activityworkbench.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

/** The app's top-level destinations. */
enum class Tab(
    val label: String,
    val icon: ImageVector,
) {
    BROWSE("Search", Icons.Filled.Search),
    EDITOR("Editor", Icons.Filled.Build),
    SAVED("Saved", Icons.Filled.Star),
}
