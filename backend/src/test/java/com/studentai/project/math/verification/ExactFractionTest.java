package com.studentai.project.math.verification;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ExactFractionTest {

    @Test
    @DisplayName("Reduces fractions by GCD and normalizes sign to numerator")
    void testReductionAndSignNormalization() {
        ExactFraction reduced = ExactFraction.of(4, 6);
        assertEquals("2/3", reduced.toDisplayString());
        assertEquals(ExactFraction.of(2, 3), reduced);

        ExactFraction negDen = ExactFraction.of(2, -4);
        assertEquals("-1/2", negDen.toDisplayString());
        assertTrue(negDen.isNegative());

        ExactFraction doubleNeg = ExactFraction.of(-6, -9);
        assertEquals("2/3", doubleNeg.toDisplayString());
        assertTrue(doubleNeg.isPositive());

        ExactFraction whole = ExactFraction.of(8, 4);
        assertEquals("2", whole.toDisplayString());
        assertTrue(whole.isWholeNumber());

        ExactFraction zero = ExactFraction.of(0, 7);
        assertEquals("0", zero.toDisplayString());
        assertTrue(zero.isZero());
    }

    @Test
    @DisplayName("Performs exact rational arithmetic with automatic reduction")
    void testExactArithmetic() {
        assertEquals(ExactFraction.of(5, 6), ExactFraction.of(1, 2).add(ExactFraction.of(1, 3)));
        assertEquals(ExactFraction.of(5, 12), ExactFraction.of(1, 4).add(ExactFraction.of(1, 6)));
        assertEquals(ExactFraction.of(1, 6), ExactFraction.of(1, 2).subtract(ExactFraction.of(1, 3)));
        assertEquals(ExactFraction.of(-1, 6), ExactFraction.of(1, 3).subtract(ExactFraction.of(1, 2)));
        assertEquals(ExactFraction.of(1, 2), ExactFraction.of(2, 3).multiply(ExactFraction.of(3, 4)));
        assertEquals(ExactFraction.of(3, 2), ExactFraction.of(1, 2).divide(ExactFraction.of(1, 3)));
    }

    @Test
    @DisplayName("Handles improper fractions and mixed number parsing")
    void testImproperAndMixedNumbers() {
        ExactFraction sum = ExactFraction.of(3, 4).add(ExactFraction.of(2, 4));
        assertEquals("5/4", sum.toDisplayString());
        assertEquals("1 1/4", sum.toMixedString());
        assertTrue(sum.isImproper());
        assertFalse(sum.isProper());

        assertEquals(sum, ExactFraction.parse("1 1/4"));
        assertEquals(ExactFraction.of(-5, 4), ExactFraction.parse("-1 1/4"));

        ExactFraction reducedImproper = ExactFraction.of(4, 6).add(ExactFraction.of(5, 6));
        assertEquals("3/2", reducedImproper.toDisplayString());
        assertEquals("1 1/2", reducedImproper.toMixedString());
    }

    @Test
    @DisplayName("Compares fractions via exact cross-multiplication")
    void testComparison() {
        assertTrue(ExactFraction.of(1, 4).compareTo(ExactFraction.of(1, 8)) > 0);
        assertTrue(ExactFraction.of(2, 5).compareTo(ExactFraction.of(2, 9)) > 0);
        assertEquals(0, ExactFraction.of(2, 4).compareTo(ExactFraction.of(1, 2)));
        assertTrue(ExactFraction.of(-1, 2).compareTo(ExactFraction.of(-1, 3)) < 0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "0.5", "1/0", "2 / 0", "abc", "1/2/3", "1 1/0", "1/2 + 1/3", "x/2"})
    @DisplayName("Rejects malformed or unsupported fraction strings")
    void testRejectsMalformedFractions(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> ExactFraction.parse(invalid));
    }

    @Test
    @DisplayName("Rejects division by zero and zero denominator")
    void testRejectsZeroDenominatorAndDivisionByZero() {
        assertThrows(IllegalArgumentException.class, () -> ExactFraction.of(1, 0));
        assertThrows(IllegalArgumentException.class, () -> ExactFraction.of(1, 2).divide(ExactFraction.ZERO));
    }
}
