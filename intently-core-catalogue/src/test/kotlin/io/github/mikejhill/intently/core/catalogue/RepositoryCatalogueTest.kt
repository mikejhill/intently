package io.github.mikejhill.activityworkbench.core.catalogue

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every file contributed under the repository's catalogue/ directory must parse. */
class RepositoryCatalogueTest {
    private val root = File(System.getProperty("workbench.catalogueDir"))

    @Test
    fun `every catalogue file parses and ids are unique`() {
        val files =
            root
                .walkTopDown()
                .filter { it.isFile && it.extension == "json" && it.parentFile.name != "schema" }
                .associate { it.relativeTo(root).invariantSeparatorsPath to it.readText() }

        val entries = CatalogueParser.parseAll(files)

        assertTrue(files.size >= 2, "Expected the seed files, found ${files.keys}")
        assertTrue(entries.size > 50, "Expected the seeded entries, found ${entries.size}")
    }

    @Test
    fun `seeded AOSP settings entries use public actions`() {
        val entries = CatalogueParser.parse(File(root, "aosp/settings.json").readText(), "aosp/settings.json")

        assertTrue(entries.all { it.action!!.startsWith("android.settings.") && it.oem == CatalogueEntry.AOSP })
    }
}
