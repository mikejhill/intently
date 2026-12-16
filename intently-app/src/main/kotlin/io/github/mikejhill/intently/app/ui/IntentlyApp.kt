package io.github.mikejhill.activityworkbench.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.mikejhill.activityworkbench.app.AppContainer
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import io.github.mikejhill.activityworkbench.feature.browse.AppDetailScreen
import io.github.mikejhill.activityworkbench.feature.browse.AppDetailViewModel
import io.github.mikejhill.activityworkbench.feature.browse.BrowseScreen
import io.github.mikejhill.activityworkbench.feature.browse.BrowseViewModel
import io.github.mikejhill.activityworkbench.feature.editor.EditorScreen
import io.github.mikejhill.activityworkbench.feature.editor.EditorViewModel
import io.github.mikejhill.activityworkbench.feature.editor.SavedRef
import io.github.mikejhill.activityworkbench.feature.saved.SavedScreen
import io.github.mikejhill.activityworkbench.feature.saved.SavedViewModel
import kotlinx.coroutines.launch

/**
 * Navigation between search, app details, the editor and saved launches. This is the composition
 * root's navigation host: it creates each screen's view model and hands it to that screen.
 */
@Suppress("ktlint:compose:vm-forwarding-check") // The host passes each view model to its one screen.
@Composable
fun WorkbenchApp(
    container: AppContainer,
    modifier: Modifier = Modifier,
    browse: BrowseViewModel =
        viewModel {
            BrowseViewModel(
                container.search,
                container.index,
                container.refreshIndex,
                container.launchIntent,
            )
        },
    editor: EditorViewModel = viewModel { EditorViewModel(container.launchIntent, container.saved, container.clock) },
    saved: SavedViewModel =
        viewModel { SavedViewModel(container.saved, container.history, container.launchIntent, container.shortcuts) },
) {
    var tab by rememberSaveable { mutableStateOf(Tab.BROWSE) }
    var detailPackage by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { text -> scope.launch { snackbar.showSnackbar(text) } }

    val openInEditor: (IntentSpec, LaunchMode, SavedRef?) -> Unit = { spec, mode, ref ->
        editor.load(spec, mode, ref)
        tab = Tab.EDITOR
    }

    BackHandler(enabled = detailPackage != null || tab != Tab.BROWSE) {
        if (tab == Tab.BROWSE) detailPackage = null else tab = Tab.BROWSE
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { entry ->
                    NavigationBarItem(
                        selected = tab == entry,
                        onClick = { tab = entry },
                        icon = { Icon(entry.icon, contentDescription = null) },
                        label = { Text(entry.label) },
                    )
                }
            }
        },
    ) { padding ->
        val content = Modifier.padding(padding).consumeWindowInsets(padding)
        when (tab) {
            Tab.BROWSE -> {
                val pkg = detailPackage
                if (pkg == null) {
                    BrowseScreen(
                        viewModel = browse,
                        onOpenApp = { detailPackage = it },
                        onEdit = { spec, mode -> openInEditor(spec, mode, null) },
                        modifier = content,
                    )
                } else {
                    AppDetailRoute(
                        packageName = pkg,
                        container = container,
                        onBack = { detailPackage = null },
                        onEdit = { spec, mode -> openInEditor(spec, mode, null) },
                        modifier = content,
                    )
                }
            }

            Tab.EDITOR -> {
                EditorScreen(editor, onMessage = showMessage, modifier = content)
            }

            Tab.SAVED -> {
                SavedScreen(
                    viewModel = saved,
                    onEdit = { launch -> openInEditor(launch.intent, launch.mode, SavedRef(launch.id, launch.name)) },
                    onEditRecord = { record -> openInEditor(record.intent, record.mode, null) },
                    onMessage = showMessage,
                    modifier = content,
                )
            }
        }
    }
}

/** App details for [packageName], with a view model scoped to that package. */
@Suppress("ktlint:compose:vm-forwarding-check") // Scopes the view model to the package, then hands it on.
@Composable
private fun AppDetailRoute(
    packageName: String,
    container: AppContainer,
    onBack: () -> Unit,
    onEdit: (IntentSpec, LaunchMode) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AppDetailViewModel =
        viewModel(
            key = "app-$packageName",
        ) { AppDetailViewModel(packageName, container.index, container.launchIntent) },
) {
    AppDetailScreen(viewModel = viewModel, onBack = onBack, onEdit = onEdit, modifier = modifier)
}
