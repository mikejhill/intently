package io.github.mikejhill.activityworkbench.core.application

import io.github.mikejhill.activityworkbench.core.catalogue.CatalogueParser
import io.github.mikejhill.activityworkbench.core.domain.ComponentKind
import io.github.mikejhill.activityworkbench.core.domain.ComponentQuery
import io.github.mikejhill.activityworkbench.core.testing.FakeCatalogueSource
import io.github.mikejhill.activityworkbench.core.testing.FakeComponentIndex
import io.github.mikejhill.activityworkbench.core.testing.TestData.indexedPackage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchWorkbenchTest {
    private val catalogue =
        CatalogueParser.parse(
            """
            {"schemaVersion":1,"entries":[
              {"id":"android.settings.WIFI_SETTINGS","label":"Wi-Fi Settings","action":"android.settings.WIFI_SETTINGS","tags":["network"]},
              {"id":"samsung.x","label":"Samsung Wi-Fi Thing","action":"x","oem":"samsung"},
              {"id":"new.y","label":"Wi-Fi Future","action":"y","minSdk":40}
            ]}
            """,
            "test",
        )
    private val index = FakeComponentIndex()

    private fun search(manufacturer: String) = SearchWorkbench(index, FakeCatalogueSource(catalogue), DeviceProfile(sdk = 36, manufacturer = manufacturer))

    @Test
    fun `combines components and catalogue entries for this device`() =
        runTest {
            index.upsert(listOf(indexedPackage("com.wifi.tool", activities = listOf("com.wifi.tool.Main"))))

            val results = search("samsung")(ComponentQuery(text = "wi")).first()

            assertEquals(listOf("com.wifi.tool.Main"), results.components.map { it.className })
            assertEquals(listOf("android.settings.WIFI_SETTINGS", "samsung.x"), results.catalogue.map { it.id })
        }

    @Test
    fun `hides other manufacturers' entries`() =
        runTest {
            val results = search("Google")(ComponentQuery(text = "wi-fi")).first()

            assertEquals(listOf("android.settings.WIFI_SETTINGS"), results.catalogue.map { it.id })
        }

    @Test
    fun `catalogue entries are omitted when not searching activities`() =
        runTest {
            val results = search("samsung")(ComponentQuery(text = "wi", kinds = setOf(ComponentKind.SERVICE))).first()

            assertTrue(results.catalogue.isEmpty())
        }

    @Test
    fun `matching needs every word somewhere in the entry`() {
        val wifi = catalogue.first()

        assertTrue(SearchWorkbench.matches(wifi, "network wifi_settings"))
        assertTrue(SearchWorkbench.matches(wifi, "  "))
        assertEquals(false, SearchWorkbench.matches(wifi, "network bluetooth"))
    }
}
