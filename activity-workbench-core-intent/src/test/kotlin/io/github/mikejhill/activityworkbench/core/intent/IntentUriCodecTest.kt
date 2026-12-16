package io.github.mikejhill.activityworkbench.core.intent

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals
import kotlin.test.assertNull

class IntentUriCodecTest {
    private val wifi = IntentSpec(action = "android.settings.WIFI_SETTINGS")

    @Test
    fun `encodes an action-only intent like Intent toUri`() {
        assertEquals("intent:#Intent;action=android.settings.WIFI_SETTINGS;end", IntentUriCodec.encode(wifi).uri)
    }

    @Test
    fun `encodes data scheme, categories, type, flags, component and extras in Android's order`() {
        val spec =
            IntentSpec(
                action = "android.intent.action.VIEW",
                data = "https://example.com/a b?q=1",
                type = "text/html",
                categories = listOf("android.intent.category.BROWSABLE"),
                component = ComponentName("com.example", "com.example.ui.Main"),
                flags = 0x10000000,
                extras =
                    listOf(
                        Extra("name", ExtraValue.StringValue("a;b=c")),
                        Extra("count", ExtraValue.IntValue(3)),
                        Extra("on", ExtraValue.BooleanValue(true)),
                    ),
            )

        val uri = IntentUriCodec.encode(spec).uri

        assertEquals(
            "intent://example.com/a b?q=1#Intent;scheme=https;action=android.intent.action.VIEW;" +
                "category=android.intent.category.BROWSABLE;type=text/html;launchFlags=0x10000000;" +
                "component=com.example/.ui.Main;S.name=a%3Bb%3Dc;i.count=3;B.on=true;end",
            uri,
        )
    }

    @Test
    fun `round trips every type the URI form carries`() {
        val spec =
            IntentSpec(
                action = "com.example.ACTION",
                data = "content://com.example.provider/items/7",
                categories = listOf("a", "b"),
                packageName = "com.example",
                flags = -0x80000000,
                extras =
                    listOf(
                        Extra("s", ExtraValue.StringValue("héllo wörld; #1")),
                        Extra("i", ExtraValue.IntValue(-5)),
                        Extra("l", ExtraValue.LongValue(Long.MAX_VALUE)),
                        Extra("z", ExtraValue.BooleanValue(false)),
                        Extra("f", ExtraValue.FloatValue(1.5f)),
                        Extra("d", ExtraValue.DoubleValue(2.25)),
                        Extra("b", ExtraValue.ByteValue(7)),
                        Extra("sh", ExtraValue.ShortValue(300)),
                        Extra("c", ExtraValue.CharValue('x')),
                        Extra("key with space", ExtraValue.StringValue("")),
                    ),
            )

        assertEquals(spec, IntentUriCodec.decode(IntentUriCodec.encode(spec).uri))
    }

    @Test
    fun `reports URI and string array extras it cannot carry`() {
        val spec =
            wifi.copy(
                extras =
                    listOf(
                        Extra("u", ExtraValue.UriValue("content://x")),
                        Extra("arr", ExtraValue.StringArrayValue(listOf("a"))),
                        Extra("kept", ExtraValue.IntValue(1)),
                    ),
            )

        val encoded = IntentUriCodec.encode(spec)

        assertEquals(listOf("u", "arr"), encoded.omitted)
        assertEquals(listOf(Extra("kept", ExtraValue.IntValue(1))), IntentUriCodec.decode(encoded.uri).extras)
    }

    @Test
    fun `decodes a short component name relative to its package`() {
        val spec = IntentUriCodec.decode("#Intent;component=com.android.settings/.Settings;end")

        assertEquals(ComponentName("com.android.settings", "com.android.settings.Settings"), spec.component)
        assertNull(spec.data)
    }

    @Test
    fun `treats a plain URI as a VIEW intent`() {
        val spec = IntentUriCodec.decode("https://example.com")

        assertEquals(IntentSpec(action = "android.intent.action.VIEW", data = "https://example.com"), spec)
    }

    @Test
    fun `rejects a fragment without end`() {
        assertThrows<IntentUriException> { IntentUriCodec.decode("intent:#Intent;action=x") }
    }

    @Test
    fun `rejects an unknown extra type`() {
        assertThrows<IntentUriException> { IntentUriCodec.decode("intent:#Intent;q.key=1;end") }
    }

    @Test
    fun `rejects a malformed typed value`() {
        assertThrows<IntentUriException> { IntentUriCodec.decode("intent:#Intent;i.count=abc;end") }
    }
}
