package io.github.ldev22live.gdxunity.engine.visualscript;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Pins today's desktop Number to Text formatting ({@code BuiltInNodes.formatNumber}, copied verbatim into generated Java and Kotlin)
 * on the values the shared fixture cannot carry (UVSG v3 review §4). Two of these are recorded defects, not intended behaviour:
 * whole numbers of magnitude 2^63 and above saturate to {@code Long.MAX_VALUE} / {@code Long.MIN_VALUE}, and small negative values
 * print "-0". Changing either is a semantic change that needs owner approval and a matching web change.
 */
class NumberToTextFormatTest {

    @Test
    void shouldWriteSpecialValuesByName() {
        assertEquals("Infinity", BuiltInNodes.formatNumber(Float.POSITIVE_INFINITY));
        assertEquals("-Infinity", BuiltInNodes.formatNumber(Float.NEGATIVE_INFINITY));
        assertEquals("NaN", BuiltInNodes.formatNumber(Float.NaN));
    }

    @Test
    void shouldWriteWholeNumbersWithoutAFractionAndOthersWithUpToThreeDecimals() {
        assertEquals("0", BuiltInNodes.formatNumber(-0f));
        assertEquals("-3", BuiltInNodes.formatNumber(-3f));
        assertEquals("16777216", BuiltInNodes.formatNumber(16777217f));
        assertEquals("0.333", BuiltInNodes.formatNumber(1f / 3f));
        assertEquals("0.063", BuiltInNodes.formatNumber(0.0625f));
        assertEquals("-0.063", BuiltInNodes.formatNumber(-0.0625f));
        assertEquals("123456.703", BuiltInNodes.formatNumber(123456.7f));
    }

    @Test
    void shouldRecordTheKnownSaturationOfVeryLargeWholeNumbers() {
        assertEquals("9223372036854775807", BuiltInNodes.formatNumber(1e20f));
        assertEquals("-9223372036854775808", BuiltInNodes.formatNumber(-1e20f));
    }

    @Test
    void shouldRecordTheKnownNegativeZeroOfSmallNegativeValues() {
        assertEquals("-0", BuiltInNodes.formatNumber(-0.0004f));
    }
}
