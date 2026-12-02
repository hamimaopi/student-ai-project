package com.studentai.project.math.verification;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class AlgebraicExpressionTest {

    @Test
    @DisplayName("Simplifies multi-variable expressions into canonical form")
    void testMultiVariableSimplification() {
        AlgebraicExpression expr = AlgebraicExpression.parse("3x + 2y + 5x + 4");
        assertEquals("8x + 2y + 4", expr.toCanonicalString());
        assertTrue(expr.isEquivalentTo(AlgebraicExpression.parse("4 + 2y + 8x")));
        assertFalse(expr.isEquivalentTo(AlgebraicExpression.parse("10xy + 4")));
    }

    @Test
    @DisplayName("Treats bare variables as coefficient 1 and -1")
    void testBareVariables() {
        assertEquals("5x + 3", AlgebraicExpression.parse("4x + x + 3").toCanonicalString());
        assertEquals("4x + 2", AlgebraicExpression.parse("5x - x + 2").toCanonicalString());
        assertEquals("x", AlgebraicExpression.parse("2x - x").toCanonicalString());
        assertEquals("-x", AlgebraicExpression.parse("x - 2x").toCanonicalString());
        assertEquals("0", AlgebraicExpression.parse("x - x").toCanonicalString());
    }

    @Test
    @DisplayName("Handles negative coefficients, leading minus, and exponents")
    void testNegativesAndExponents() {
        assertEquals("-3x + 4", AlgebraicExpression.parse("5x - 8x + 4").toCanonicalString());
        assertEquals("-6x + 2", AlgebraicExpression.parse("-3x + 5x - 8x + 2").toCanonicalString());
        assertEquals("5x^2 + 4", AlgebraicExpression.parse("2x^2 + 3x^2 + 4").toCanonicalString());
        assertEquals("5xy", AlgebraicExpression.parse("3xy + 2yx").toCanonicalString());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "   ",
            "3(x + 2)",
            "3*x + 2",
            "3x / 2",
            "1.5x + 2",
            "3x + 2 = 5",
            "x^0 + 2",
            "x^-2 + 3",
            "xx + 1",
            "3x + - 2x",
            "3x ++ 2x",
            "3x +",
            "x^ + 2",
            "3x2 + 1",
            "3x 2y"
    })
    @DisplayName("Strictly rejects unsupported or malformed algebraic expressions")
    void testRejectsUnsupportedExpressions(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> AlgebraicExpression.parse(invalid));
    }
}
