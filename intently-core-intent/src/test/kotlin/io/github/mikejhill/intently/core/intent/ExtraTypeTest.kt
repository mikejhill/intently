package io.github.mikejhill.activityworkbench.core.intent

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ExtraTypeTest {
    @ParameterizedTest(name = "{0} reads \"{1}\"")
    @CsvSource(
        "INT, 42",
        "INT, -7",
        "LONG, 9000000000",
        "BOOLEAN, true",
        "FLOAT, 1.25",
        "DOUBLE, 3.5",
        "URI, content://media/external/images/1",
        "BYTE, 12",
        "SHORT, 300",
        "CHAR, q",
    )
    fun `accepts valid text and shows it back unchanged`(
        type: ExtraType,
        text: String,
    ) {
        val result = assertIs<ExtraParseResult.Valid>(type.parse(text))

        assertEquals(type, result.value.type)
        assertEquals(text, result.value.displayText())
    }

    @ParameterizedTest(name = "{0} rejects \"{1}\"")
    @CsvSource(
        "INT, 4.2",
        "INT, 99999999999",
        "LONG, ten",
        "BOOLEAN, maybe",
        "FLOAT, NaN",
        "DOUBLE, Infinity",
        "URI, no-scheme",
        "BYTE, 200",
        "CHAR, ab",
    )
    fun `rejects invalid text with a reason`(
        type: ExtraType,
        text: String,
    ) {
        val result = assertIs<ExtraParseResult.Invalid>(type.parse(text))

        assert(result.problem.contains(text)) { result.problem }
    }

    @Test
    fun `boolean accepts common spellings`() {
        assertEquals(ExtraParseResult.Valid(ExtraValue.BooleanValue(true)), ExtraType.BOOLEAN.parse(" YES "))
        assertEquals(ExtraParseResult.Valid(ExtraValue.BooleanValue(false)), ExtraType.BOOLEAN.parse("0"))
    }

    @Test
    fun `string arrays split on unescaped commas and round trip through display text`() {
        val value = ExtraValue.StringArrayValue(listOf("a,b", "c\\d", ""))

        assertEquals(ExtraParseResult.Valid(value), ExtraType.STRING_ARRAY.parse(value.displayText()))
        assertEquals(ExtraValue.StringArrayValue(emptyList()), (ExtraType.STRING_ARRAY.parse("") as ExtraParseResult.Valid).value)
    }

    @Test
    fun `strings keep surrounding whitespace`() {
        assertEquals(ExtraParseResult.Valid(ExtraValue.StringValue("  padded ")), ExtraType.STRING.parse("  padded "))
    }

    @Test
    fun `ids map back to types`() {
        ExtraType.entries.forEach { assertEquals(it, ExtraType.fromId(it.id)) }
        assertEquals(null, ExtraType.fromId("bundle"))
    }
}
