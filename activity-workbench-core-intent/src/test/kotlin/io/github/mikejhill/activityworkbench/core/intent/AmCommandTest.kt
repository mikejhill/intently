package io.github.mikejhill.activityworkbench.core.intent

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.assertEquals

class AmCommandTest {
    @Test
    fun `renders a bare action start`() {
        val rendering = AmCommand.render(IntentSpec(action = "android.settings.WIFI_SETTINGS"), LaunchMode.START_ACTIVITY)

        assertEquals("am start -a android.settings.WIFI_SETTINGS", rendering.amCommand)
        assertEquals("adb shell \"am start -a android.settings.WIFI_SETTINGS\"", rendering.adbCommand)
    }

    @Test
    fun `quotes inner-class components and values with spaces for both shells`() {
        val spec =
            IntentSpec(
                component = ComponentName("com.android.settings", "com.android.settings.Settings\$WifiSettingsActivity"),
                extras = listOf(Extra("title", ExtraValue.StringValue("it's on"))),
            )

        val rendering = AmCommand.render(spec, LaunchMode.START_ACTIVITY)

        assertEquals("am start -n 'com.android.settings/.Settings\$WifiSettingsActivity' --es title 'it'\\''s on'", rendering.amCommand)
        assertEquals(
            "adb shell \"am start -n 'com.android.settings/.Settings\\\$WifiSettingsActivity' --es title 'it'\\\\''s on'\"",
            rendering.adbCommand,
        )
    }

    @Test
    fun `uses the subcommand and typed options for each mode`() {
        val spec =
            IntentSpec(
                action = "com.example.PING",
                packageName = "com.example",
                flags = 0x10000000,
                extras =
                    listOf(
                        Extra("z", ExtraValue.BooleanValue(true)),
                        Extra("i", ExtraValue.IntValue(1)),
                        Extra("l", ExtraValue.LongValue(2)),
                        Extra("f", ExtraValue.FloatValue(1.5f)),
                        Extra("d", ExtraValue.DoubleValue(2.5)),
                        Extra("u", ExtraValue.UriValue("content://a/b")),
                        Extra("a", ExtraValue.StringArrayValue(listOf("x,y", "z"))),
                        Extra("b", ExtraValue.ByteValue(1)),
                    ),
            )

        val rendering = AmCommand.render(spec, LaunchMode.SEND_BROADCAST)

        assertEquals(
            "am broadcast -a com.example.PING -p com.example -f 0x10000000 --ez z true --ei i 1 --el l 2 " +
                "--ef f 1.5 --ed d 2.5 --eu u content://a/b --esa a 'x\\,y,z'",
            rendering.amCommand,
        )
        assertEquals(listOf("b"), rendering.omitted)
        assertEquals("start-service", AmCommand.subcommand(LaunchMode.START_SERVICE))
    }

    @Test
    fun `parses what it renders, including through the adb wrapper`() {
        val spec =
            IntentSpec(
                action = "android.intent.action.VIEW",
                data = "https://example.com/?a=1&b=2",
                type = "text/plain",
                categories = listOf("android.intent.category.DEFAULT"),
                component = ComponentName("com.example", "com.example.Outer\$Inner"),
                flags = 0x14000000,
                extras =
                    listOf(
                        Extra("s", ExtraValue.StringValue("quote \" dollar \$HOME 'single'")),
                        Extra("arr", ExtraValue.StringArrayValue(listOf("a,b", "c"))),
                        Extra("n", ExtraValue.LongValue(9)),
                    ),
            )
        val rendering = AmCommand.render(spec, LaunchMode.START_ACTIVITY)

        assertEquals(AmParse(spec, LaunchMode.START_ACTIVITY, emptyList()), AmCommandParser.parse(rendering.amCommand))
        assertEquals(AmParse(spec, LaunchMode.START_ACTIVITY, emptyList()), AmCommandParser.parse(rendering.adbCommand))
    }

    @Test
    fun `parses named flags and reports skipped options`() {
        val parse = AmCommandParser.parse("adb -s R5CT shell am start -W --user 0 --activity-clear-top -n com.x/.Main")

        assertEquals(0x04000000, parse.spec.flags)
        assertEquals(ComponentName("com.x", "com.x.Main"), parse.spec.component)
        assertEquals(listOf("Option -W was skipped.", "Option --user was skipped."), parse.warnings)
    }

    @Test
    fun `rejects commands that are not intent commands`() {
        assertThrows<IllegalArgumentException> { AmCommandParser.parse("am force-stop com.x") }
        assertThrows<IllegalArgumentException> { AmCommandParser.parse("am start --ei count many") }
    }
}
