package io.github.mikejhill.activityworkbench.core.intent

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IntentSpecTest {
    @Test
    fun `an empty intent cannot be sent`() {
        assertEquals(listOf("Set an action, data URI, MIME type or component."), IntentSpec().problems(LaunchMode.START_ACTIVITY))
    }

    @Test
    fun `services need an explicit target`() {
        val implicit = IntentSpec(action = "com.example.SYNC")

        assertEquals(1, implicit.problems(LaunchMode.START_SERVICE).size)
        assertTrue(implicit.copy(packageName = "com.example").problems(LaunchMode.START_SERVICE).isEmpty())
    }

    @Test
    fun `duplicate and blank extra keys are problems`() {
        val spec =
            IntentSpec(
                action = "a",
                extras =
                    listOf(
                        Extra("k", ExtraValue.IntValue(1)),
                        Extra("k", ExtraValue.IntValue(2)),
                        Extra(" ", ExtraValue.IntValue(3)),
                    ),
            )

        assertEquals(listOf("Extra \"k\" is set more than once.", "Every extra needs a key."), spec.problems(LaunchMode.START_ACTIVITY))
    }

    @Test
    fun `json round trips every extra type`() {
        val spec =
            IntentSpec(
                action = "a",
                type = "image/*",
                component = ComponentName("p", "p.C"),
                extras = ExtraType.entries.map { Extra(it.id, sample(it)) },
            )

        assertEquals(spec, IntentSpecJson.decode(IntentSpecJson.encode(spec)))
    }

    @Test
    fun `json ignores unknown keys and rejects garbage`() {
        assertEquals(IntentSpec(action = "a"), IntentSpecJson.decode("""{"action":"a","future":1}"""))
        assertThrows<IllegalArgumentException> { IntentSpecJson.decode("not json") }
    }

    @Test
    fun `component names flatten and unflatten`() {
        val inner = ComponentName("com.a", "com.b.C")

        assertEquals("com.a/com.b.C", inner.flattenToShortString())
        assertEquals(inner, ComponentName.unflatten("com.a/com.b.C"))
        assertEquals(null, ComponentName.unflatten("com.a"))
        assertEquals(null, ComponentName.unflatten("com.a/"))
    }

    @Test
    fun `flags decompose into named flags for the mode`() {
        val (activity, leftover) = IntentFlag.decompose(0x10000000 or 0x04000000 or 0x00000100, LaunchMode.START_ACTIVITY)

        assertEquals(listOf(IntentFlag.ACTIVITY_CLEAR_TOP, IntentFlag.ACTIVITY_NEW_TASK), activity)
        assertEquals(0x00000100, leftover)
        assertEquals(listOf(IntentFlag.RECEIVER_FOREGROUND), IntentFlag.decompose(0x10000000, LaunchMode.SEND_BROADCAST).first)
    }

    private fun sample(type: ExtraType): ExtraValue =
        when (type) {
            ExtraType.STRING -> ExtraValue.StringValue("s")
            ExtraType.INT -> ExtraValue.IntValue(1)
            ExtraType.LONG -> ExtraValue.LongValue(2)
            ExtraType.BOOLEAN -> ExtraValue.BooleanValue(true)
            ExtraType.FLOAT -> ExtraValue.FloatValue(1f)
            ExtraType.DOUBLE -> ExtraValue.DoubleValue(2.0)
            ExtraType.URI -> ExtraValue.UriValue("content://x")
            ExtraType.STRING_ARRAY -> ExtraValue.StringArrayValue(listOf("a", "b"))
            ExtraType.BYTE -> ExtraValue.ByteValue(3)
            ExtraType.SHORT -> ExtraValue.ShortValue(4)
            ExtraType.CHAR -> ExtraValue.CharValue('c')
        }
}
