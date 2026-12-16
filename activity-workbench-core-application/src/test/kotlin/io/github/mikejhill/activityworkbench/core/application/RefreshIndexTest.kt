package io.github.mikejhill.activityworkbench.core.application

import io.github.mikejhill.activityworkbench.core.testing.FakeComponentIndex
import io.github.mikejhill.activityworkbench.core.testing.FakePackageScanner
import io.github.mikejhill.activityworkbench.core.testing.TestData.indexedPackage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class RefreshIndexTest {
    private val scanner = FakePackageScanner(listOf(indexedPackage("com.a"), indexedPackage("com.b")))
    private val index = FakeComponentIndex()
    private val refresh = RefreshIndex(scanner, index)

    @Test
    fun `first refresh indexes every package`() =
        runTest {
            assertEquals(RefreshSummary(added = 2, updated = 0, removed = 0), refresh())
            assertEquals(setOf("com.a", "com.b"), index.stored.keys)
        }

    @Test
    fun `later refreshes rescan only changed packages and drop removed ones`() =
        runTest {
            refresh()
            scanner.scanned.clear()
            scanner.installed["com.a"] = indexedPackage("com.a", versionCode = 2)
            scanner.installed.remove("com.b")
            scanner.installed["com.c"] = indexedPackage("com.c")

            assertEquals(RefreshSummary(added = 1, updated = 1, removed = 1), refresh())
            assertEquals(listOf("com.a", "com.c"), scanner.scanned.sorted())
            assertEquals(setOf("com.a", "com.c"), index.stored.keys)
        }

    @Test
    fun `a package refresh removes an uninstalled package`() =
        runTest {
            refresh()
            scanner.installed.remove("com.a")

            refresh.refreshPackage("com.a")

            assertEquals(setOf("com.b"), index.stored.keys)
        }
}
