package io.github.mikejhill.activityworkbench.app

import android.content.Context
import android.util.Log
import io.github.mikejhill.activityworkbench.core.application.CatalogueSource
import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueEntry
import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueException
import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Reads the catalogue bundled under assets/catalogue at build time, once. */
class AssetCatalogueSource(
    context: Context,
) : CatalogueSource {
    private val assets = context.applicationContext.assets
    private val mutex = Mutex()
    private var cached: List<CatalogueEntry>? = null

    override suspend fun entries(): List<CatalogueEntry> =
        mutex.withLock {
            cached ?: withContext(Dispatchers.IO) { load() }.also { cached = it }
        }

    private fun load(): List<CatalogueEntry> {
        val files = mutableMapOf<String, String>()

        fun walk(path: String) {
            val children = assets.list(path).orEmpty()
            if (children.isEmpty()) {
                if (path.endsWith(".json")) {
                    files[path.removePrefix("$ROOT/")] =
                        assets.open(path).bufferedReader().use { it.readText() }
                }
            } else {
                children.forEach { walk("$path/$it") }
            }
        }
        walk(ROOT)
        return try {
            CatalogueParser.parseAll(files)
        } catch (e: CatalogueException) {
            // The build's catalogue tests reject invalid files, so this only happens with a bad local edit.
            Log.e(TAG, "Bundled catalogue is invalid", e)
            emptyList()
        }
    }

    private companion object {
        const val ROOT = "catalogue"
        const val TAG = "Catalogue"
    }
}
