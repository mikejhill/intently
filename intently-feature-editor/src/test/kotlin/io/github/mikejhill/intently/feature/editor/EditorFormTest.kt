package io.github.mikejhill.activityworkbench.feature.editor

import io.github.mikejhill.activityworkbench.core.intent.ComponentName
import io.github.mikejhill.activityworkbench.core.intent.Extra
import io.github.mikejhill.activityworkbench.core.intent.ExtraType
import io.github.mikejhill.activityworkbench.core.intent.ExtraValue
import io.github.mikejhill.activityworkbench.core.intent.IntentSpec
import io.github.mikejhill.activityworkbench.core.intent.LaunchMode
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class EditorFormTest {
    @Test
    fun `blank fields are unset and typed extras parse`() {
        val form =
            EditorForm(
                action = " android.intent.action.VIEW ",
                component = "com.x/.Main",
                extras = listOf(ExtraField(1, "n", ExtraType.INT, "5")),
            )

        val result = assertIs<FormResult.Valid>(form.build())

        assertEquals(
            IntentSpec(
                action = "android.intent.action.VIEW",
                component = ComponentName("com.x", "com.x.Main"),
                extras = listOf(Extra("n", ExtraValue.IntValue(5))),
            ),
            result.spec,
        )
        assertEquals(emptyList(), result.problems)
    }

    @Test
    fun `reports every field that does not parse`() {
        val form =
            EditorForm(
                component = "nopackage",
                extras = listOf(ExtraField(7, "n", ExtraType.INT, "five"), ExtraField(8, "ok", ExtraType.STRING, "x")),
            )

        val result = assertIs<FormResult.Invalid>(form.build())

        assertEquals(setOf(EditorForm.COMPONENT_FIELD, EditorForm.extraField(7)), result.errors.keys)
    }

    @Test
    fun `mode problems are reported for a valid form`() {
        val result = assertIs<FormResult.Valid>(EditorForm(action = "a", mode = LaunchMode.START_SERVICE).build())

        assertEquals(1, result.problems.size)
    }

    @Test
    fun `a spec loads into the form and builds back unchanged`() {
        val spec =
            IntentSpec(
                action = "a",
                data = "content://x",
                type = "image/png",
                categories = listOf("c"),
                component = ComponentName("p", "p.C"),
                packageName = "p",
                flags = 3,
                extras = listOf(Extra("s", ExtraValue.StringArrayValue(listOf("a,b", "c")))),
            )

        assertEquals(spec, assertIs<FormResult.Valid>(EditorForm.from(spec, LaunchMode.START_ACTIVITY).build()).spec)
    }

    @Test
    fun `import reads adb commands, intent URIs and JSON`() {
        val adb = IntentImport.parse("adb shell am broadcast -a x.Y --ei n 1")
        assertEquals(LaunchMode.SEND_BROADCAST, adb.mode)
        assertEquals(IntentSpec(action = "x.Y", extras = listOf(Extra("n", ExtraValue.IntValue(1)))), adb.spec)

        assertEquals(IntentSpec(action = "a"), IntentImport.parse("intent:#Intent;action=a;end").spec)
        assertEquals(IntentSpec(action = "a"), IntentImport.parse("""{"action":"a"}""").spec)
    }
}
