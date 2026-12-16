package io.github.mikejhill.activityworkbench.core.catalogue

import io.github.mikejhill.activityworkbench.core.intent.ComponentName
import io.github.mikejhill.activityworkbench.core.intent.Extra
import io.github.mikejhill.activityworkbench.core.intent.ExtraType
import io.github.mikejhill.activityworkbench.core.intent.ExtraValue
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogueParserTest {
    private fun file(vararg entries: String) = """{"schemaVersion":1,"entries":[${entries.joinToString(",")}]}"""

    @Test
    fun `parses a full entry`() {
        val text =
            file(
                """
                {"id":"samsung.battery","label":"Battery","description":"d","component":"com.samsung.android.lool/com.samsung.android.sm.battery.ui.BatteryActivity",
                 "categories":["c"],"mode":"start_activity_for_result","oem":"samsung","minSdk":31,"maxSdk":36,"verified":true,"tags":["t"],
                 "extras":[{"key":"k","type":"int","required":true,"example":"5","description":"e"}]}
                """,
            )

        val entry = CatalogueParser.parse(text, "samsung/battery.json").single()

        assertEquals(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"), entry.component)
        assertEquals(LaunchMode.START_ACTIVITY_FOR_RESULT, entry.mode)
        assertEquals(listOf(CatalogueExtra("k", ExtraType.INT, "e", true, "5")), entry.extras)
        assertEquals("samsung/battery.json", entry.source)
        assertTrue(entry.verified)
    }

    @Test
    fun `fills defaults`() {
        val entry = CatalogueParser.parse(file("""{"id":"a.B","label":"B","action":"a.B"}"""), "f").single()

        assertEquals(CatalogueEntry.AOSP, entry.oem)
        assertEquals(LaunchMode.START_ACTIVITY, entry.mode)
        assertFalse(entry.verified)
    }

    @Test
    fun `builds an intent with example extras only`() {
        val entry =
            CatalogueParser
                .parse(
                    file(
                        """{"id":"x","label":"X","action":"x","data":"package:p",
                        "extras":[{"key":"with","type":"long","example":"7"},{"key":"without","type":"string"}]}""",
                    ),
                    "f",
                ).single()

        assertEquals(
            IntentSpec(action = "x", data = "package:p", extras = listOf(Extra("with", ExtraValue.LongValue(7)))),
            entry.toIntentSpec(),
        )
    }

    @Test
    fun `matches OEM and SDK range`() {
        val entry = CatalogueParser.parse(file("""{"id":"x","label":"X","action":"x","oem":"samsung","minSdk":33,"maxSdk":35}"""), "f").single()

        assertTrue(entry.appliesTo(34, "Samsung"))
        assertFalse(entry.appliesTo(32, "samsung"))
        assertFalse(entry.appliesTo(36, "samsung"))
        assertFalse(entry.appliesTo(34, "Google"))
    }

    @Test
    fun `rejects entries that break rules`() {
        val bad =
            listOf(
                """{"id":"x","label":"X"}""",
                """{"id":"x y","label":"X","action":"a"}""",
                """{"id":"x","label":" ","action":"a"}""",
                """{"id":"x","label":"X","component":"nopackage"}""",
                """{"id":"x","label":"X","action":"a","oem":"Samsung"}""",
                """{"id":"x","label":"X","action":"a","minSdk":34,"maxSdk":33}""",
                """{"id":"x","label":"X","action":"a","mode":"teleport"}""",
                """{"id":"x","label":"X","action":"a","extras":[{"key":"k","type":"bundle"}]}""",
                """{"id":"x","label":"X","action":"a","extras":[{"key":"k","type":"int","example":"one"}]}""",
                """{"id":"x","label":"X","action":"a","extras":[{"key":"k","type":"int"},{"key":"k","type":"int"}]}""",
                """{"id":"x","label":"X","action":"a","unknownField":1}""",
            )

        bad.forEach { entry ->
            assertThrows<CatalogueException>(entry) { CatalogueParser.parse(file(entry), "f") }
        }
    }

    @Test
    fun `rejects duplicate ids within and across files and newer schema versions`() {
        val one = """{"id":"x","label":"X","action":"a"}"""

        assertThrows<CatalogueException> { CatalogueParser.parse(file(one, one), "f") }
        assertThrows<CatalogueException> { CatalogueParser.parseAll(mapOf("a" to file(one), "b" to file(one))) }
        assertThrows<CatalogueException> { CatalogueParser.parse("""{"schemaVersion":2,"entries":[]}""", "f") }
        assertThrows<CatalogueException> { CatalogueParser.parse("[]", "f") }
    }
}
