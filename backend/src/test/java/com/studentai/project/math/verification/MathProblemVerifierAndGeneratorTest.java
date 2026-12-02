package com.studentai.project.math.verification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static com.studentai.project.math.verification.MathProblemVerifier.*;
import static org.junit.jupiter.api.Assertions.*;

class MathProblemVerifierAndGeneratorTest {

    private MathProblemVerifier verifier;
    private MathProblemGenerator generator;

    @BeforeEach
    void setUp() {
        verifier = new MathProblemVerifier();
        generator = new MathProblemGenerator(verifier, new Random(42L));
    }

    // =========================================================================
    // FRACTIONS — ALL 5 MISCONCEPTIONS
    // =========================================================================

    @Test
    @DisplayName("Fractions #1: Adding Numerators and Denominators Separately (including reduction)")
    void testFractionsMisconception1() {
        VerifiedMathProblem p1 = verifier.verify(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/2 + 1/3");
        assertEquals("5/6", p1.getVerifiedCorrectAnswer());
        assertEquals("2/5", p1.getPrimaryMisconceptionAnswer());
        assertTrue(verifier.isCorrectAnswer(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/2 + 1/3", "5/6"));
        assertTrue(verifier.isValidMisconceptionAnswer(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/2 + 1/3", "2/5"));
        assertFalse(verifier.isValidMisconceptionAnswer(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/2 + 1/3", "5/6"));
        // Must reject Misconception #5's answer (2/3) under Misconception #1
        assertFalse(verifier.isValidMisconceptionAnswer(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/2 + 1/3", "2/3"));
        // Must reject arbitrary unrelated arithmetic error
        assertFalse(verifier.isValidMisconceptionAnswer(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/2 + 1/3", "3/7"));

        // Fraction reduction case: 1/4 + 1/6 = 5/12; buggy 2/10 = 1/5
        VerifiedMathProblem p2 = verifier.verify(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/4 + 1/6");
        assertEquals("5/12", p2.getVerifiedCorrectAnswer());
        assertEquals("1/5", p2.getPrimaryMisconceptionAnswer());
        assertTrue(verifier.isValidMisconceptionAnswer(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/4 + 1/6", "2/10"));
    }

    @Test
    @DisplayName("Fractions #2: Larger Denominator Means Larger Fraction + rejects accidental equality")
    void testFractionsMisconception2() {
        VerifiedMathProblem p = verifier.verify(LARGER_DENOMINATOR_MEANS_LARGER_FRACTION, "1/4 vs 1/8");
        assertEquals("1/4", p.getVerifiedCorrectAnswer());
        assertEquals("1/8", p.getPrimaryMisconceptionAnswer());
        assertTrue(verifier.isCorrectAnswer(LARGER_DENOMINATOR_MEANS_LARGER_FRACTION, "1/4 vs 1/8", "1/4"));
        assertTrue(verifier.isValidMisconceptionAnswer(LARGER_DENOMINATOR_MEANS_LARGER_FRACTION, "1/4 vs 1/8", "1/8"));

        // Accidental equality case: 5/6 has larger denominator AND IS larger than 1/2 -> must be rejected!
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(LARGER_DENOMINATOR_MEANS_LARGER_FRACTION, "1/2 vs 5/6"));
        // Equal fractions must be rejected
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(LARGER_DENOMINATOR_MEANS_LARGER_FRACTION, "1/2 vs 2/4"));
    }

    @Test
    @DisplayName("Fractions #3: Fractions Must Always Be Less Than One Whole (improper fractions & reduction)")
    void testFractionsMisconception3() {
        VerifiedMathProblem p1 = verifier.verify(FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE, "3/4 + 2/4");
        assertEquals("5/4", p1.getVerifiedCorrectAnswer());
        assertEquals("4/5", p1.getPrimaryMisconceptionAnswer());
        assertTrue(p1.getValidMisconceptionAnswers().contains("4/5"));
        assertTrue(p1.getValidMisconceptionAnswers().contains("1"));
        assertTrue(verifier.isCorrectAnswer(FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE, "3/4 + 2/4", "1 1/4"));
        assertTrue(verifier.isValidMisconceptionAnswer(FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE, "3/4 + 2/4", "4/5"));
        assertTrue(verifier.isValidMisconceptionAnswer(FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE, "3/4 + 2/4", "4/4"));

        // Reduction case: 4/6 + 5/6 = 9/6 = 3/2; inverted 6/9 = 2/3
        VerifiedMathProblem p2 = verifier.verify(FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE, "4/6 + 5/6");
        assertEquals("3/2", p2.getVerifiedCorrectAnswer());
        assertEquals("2/3", p2.getPrimaryMisconceptionAnswer());

        // Sum <= 1 whole must be rejected
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE, "1/4 + 2/4"));
        // Whole number sum (4/4 = 1) must be rejected
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE, "2/4 + 2/4"));
    }

    @Test
    @DisplayName("Fractions #4: Multiplying Fractions Always Makes Them Bigger (including reduction)")
    void testFractionsMisconception4() {
        VerifiedMathProblem p1 = verifier.verify(MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER, "1/2 * 1/3");
        assertEquals("1/6", p1.getVerifiedCorrectAnswer());
        assertEquals("5/6", p1.getPrimaryMisconceptionAnswer());
        assertTrue(ExactFraction.parse(p1.getPrimaryMisconceptionAnswer()).compareTo(ExactFraction.of(1, 2)) > 0);
        assertTrue(verifier.isValidMisconceptionAnswer(MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER, "1/2 * 1/3", "5/6"));
        assertTrue(verifier.isValidMisconceptionAnswer(MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER, "1/2 * 1/3", "3/2"));
        assertFalse(verifier.isValidMisconceptionAnswer(MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER, "1/2 * 1/3", "1/6"));

        // Reduction case: 2/3 * 3/4 = 6/12 = 1/2
        VerifiedMathProblem p2 = verifier.verify(MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER, "2/3 * 3/4");
        assertEquals("1/2", p2.getVerifiedCorrectAnswer());
        assertEquals("17/12", p2.getPrimaryMisconceptionAnswer());

        // Improper factor (>= 1) must be rejected
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER, "3/2 * 1/3"));
    }

    @Test
    @DisplayName("Fractions #5: Denominators Don't Need to Match — clearly distinguishable from Fractions #1")
    void testFractionsMisconception5DistinguishableFrom1() {
        VerifiedMathProblem m1 = verifier.verify(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/2 + 1/3");
        VerifiedMathProblem m5 = verifier.verify(DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION, "1/2 + 1/3");

        assertEquals("5/6", m1.getVerifiedCorrectAnswer());
        assertEquals("5/6", m5.getVerifiedCorrectAnswer());

        // #1 adds denominators (2/5), #5 keeps one existing denominator (2/3 or 2/2 = 1)
        assertEquals("2/5", m1.getPrimaryMisconceptionAnswer());
        assertEquals("2/3", m5.getPrimaryMisconceptionAnswer());
        assertTrue(m5.getValidMisconceptionAnswers().contains("2/3"));
        assertTrue(m5.getValidMisconceptionAnswers().contains("1"));
        assertFalse(m5.getValidMisconceptionAnswers().contains("2/5"));

        assertFalse(verifier.isValidMisconceptionAnswer(DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION, "1/2 + 1/3", "2/5"));
        assertTrue(verifier.isValidMisconceptionAnswer(DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION, "1/2 + 1/3", "2/3"));

        // Reduction case: 1/2 + 1/4 = 3/4; keeping denom 4 gives 2/4 = 1/2, keeping denom 2 gives 2/2 = 1
        VerifiedMathProblem m5Red = verifier.verify(DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION, "1/2 + 1/4");
        assertEquals("3/4", m5Red.getVerifiedCorrectAnswer());
        assertEquals("1/2", m5Red.getPrimaryMisconceptionAnswer());
        assertTrue(verifier.isValidMisconceptionAnswer(DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION, "1/2 + 1/4", "2/4"));
        assertTrue(verifier.isValidMisconceptionAnswer(DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION, "1/2 + 1/4", "2/2"));
    }

    // =========================================================================
    // COMBINING LIKE TERMS — ALL 4 MISCONCEPTIONS
    // =========================================================================

    @Test
    @DisplayName("Algebra #1: Combining All Terms Regardless of Variable matches Matty/Melinda/Toby patterns")
    void testAlgebraMisconception1() {
        VerifiedMathProblem p = verifier.verify(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3x + 2y + 5x + 4");
        assertEquals("8x + 2y + 4", p.getVerifiedCorrectAnswer());
        assertEquals(List.of("10xy + 4", "8x + 6y", "14xy"), p.getValidMisconceptionAnswers());
        assertEquals("10xy + 4", p.getStudentMisconceptionAnswers().get("Matty"));
        assertEquals("8x + 6y", p.getStudentMisconceptionAnswers().get("Melinda"));
        assertEquals("14xy", p.getStudentMisconceptionAnswers().get("Toby"));

        assertTrue(verifier.isCorrectAnswer(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3x + 2y + 5x + 4", "4 + 2y + 8x"));
        assertTrue(verifier.isValidMisconceptionAnswer(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3x + 2y + 5x + 4", "10xy + 4"));
        assertTrue(verifier.isValidMisconceptionAnswer(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3x + 2y + 5x + 4", "8x + 6y"));
        assertTrue(verifier.isValidMisconceptionAnswer(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3x + 2y + 5x + 4", "14xy"));
        assertFalse(verifier.isValidMisconceptionAnswer(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3x + 2y + 5x + 4", "8x + 2y + 4"));
        assertFalse(verifier.isValidMisconceptionAnswer(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3x + 2y + 5x + 4", "99xy"));

        // Single-term simplification cannot trigger unlike-term misconception -> rejected
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3x + 5x"));
    }

    @Test
    @DisplayName("Algebra #2: Lone Variable Has No Coefficient (positive & negative bare variables + accidental equality)")
    void testAlgebraMisconception2() {
        VerifiedMathProblem p1 = verifier.verify(LONE_VARIABLE_HAS_NO_COEFFICIENT, "4x + x + 3");
        assertEquals("5x + 3", p1.getVerifiedCorrectAnswer());
        assertEquals("4x + 3", p1.getPrimaryMisconceptionAnswer());

        VerifiedMathProblem p2 = verifier.verify(LONE_VARIABLE_HAS_NO_COEFFICIENT, "5x - x + 2");
        assertEquals("4x + 2", p2.getVerifiedCorrectAnswer());
        assertEquals("5x + 2", p2.getPrimaryMisconceptionAnswer());

        // Multi-variable bare term
        VerifiedMathProblem p3 = verifier.verify(LONE_VARIABLE_HAS_NO_COEFFICIENT, "3x + y + 2x");
        assertEquals("5x + y", p3.getVerifiedCorrectAnswer());
        assertEquals("5x", p3.getPrimaryMisconceptionAnswer());

        // Accidental equality case: +x and -x cancel, so dropping bare vars produces the exact same answer 4x -> must reject!
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(LONE_VARIABLE_HAS_NO_COEFFICIENT, "4x + x - x"));

        // No bare variable at all -> must reject!
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(LONE_VARIABLE_HAS_NO_COEFFICIENT, "4x + 2x + 3"));
    }

    @Test
    @DisplayName("Algebra #3: Sign Errors When Subtracting Like Terms (negative result & grouped subtraction)")
    void testAlgebraMisconception3() {
        // Negative result case: 5x - 8x + 4 = -3x + 4; dropping negative sign -> 3x + 4; ignoring minus -> 13x + 4
        VerifiedMathProblem p1 = verifier.verify(SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS, "5x - 8x + 4");
        assertEquals("-3x + 4", p1.getVerifiedCorrectAnswer());
        assertTrue(p1.getValidMisconceptionAnswers().contains("3x + 4"));
        assertTrue(p1.getValidMisconceptionAnswers().contains("13x + 4"));
        assertFalse(verifier.isValidMisconceptionAnswer(SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS, "5x - 8x + 4", "-3x + 4"));

        // Grouped subtraction case: 7x - 3x + 2x = 6x; grouping -(3x+2x) -> 2x; ignoring minus -> 12x
        VerifiedMathProblem p2 = verifier.verify(SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS, "7x - 3x + 2x");
        assertEquals("6x", p2.getVerifiedCorrectAnswer());
        assertTrue(p2.getValidMisconceptionAnswers().contains("2x"));
        assertTrue(p2.getValidMisconceptionAnswers().contains("12x"));

        // No subtraction of like variable terms -> must reject!
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS, "5x + 3x - 4"));
    }

    @Test
    @DisplayName("Algebra #4: Adding Exponents When Combining Like Terms (linear, higher power, accidental cancellation)")
    void testAlgebraMisconception4() {
        VerifiedMathProblem p1 = verifier.verify(ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS, "2x + 3x + 4");
        assertEquals("5x + 4", p1.getVerifiedCorrectAnswer());
        assertEquals("5x^2 + 4", p1.getPrimaryMisconceptionAnswer());
        assertTrue(verifier.isValidMisconceptionAnswer(ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS, "2x + 3x + 4", "5x^2 + 4"));

        VerifiedMathProblem p2 = verifier.verify(ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS, "2x^2 + 3x^2 + 1");
        assertEquals("5x^2 + 1", p2.getVerifiedCorrectAnswer());
        assertEquals("5x^4 + 1", p2.getPrimaryMisconceptionAnswer());

        // Accidental equality case: 3x - 3x + 4 simplifies to 4; 0x^2 + 4 is also 4 -> must reject!
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS, "3x - 3x + 4"));
    }

    // =========================================================================
    // REJECTION OF UNSUPPORTED INPUTS & STRESS-TEST OF GENERATOR
    // =========================================================================

    @Test
    @DisplayName("Rejects unsupported misconception codes and malformed expressions")
    void testRejectsUnsupportedInputs() {
        assertFalse(verifier.isSupportedMisconception("DIVIDING_BEFORE_UNDOING_ADDITION"));
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify("DIVIDING_BEFORE_UNDOING_ADDITION", "2x + 3 = 7"));
        assertThrows(IllegalArgumentException.class, () ->
                generator.generate("DIVIDING_BEFORE_UNDOING_ADDITION"));
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "0.5 + 0.25"));
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY, "1/0 + 1/2"));
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE, "3(x + 2y)"));
        assertThrows(IllegalArgumentException.class, () ->
                verifier.verify(LONE_VARIABLE_HAS_NO_COEFFICIENT, "3x + x = 8"));
    }

    @Test
    @DisplayName("Generator produces mathematically verified problems across all 9 misconceptions (25 iterations each)")
    void testGeneratorAcrossAllNineMisconceptions() {
        List<String> allNineCodes = List.of(
                ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY,
                LARGER_DENOMINATOR_MEANS_LARGER_FRACTION,
                FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE,
                MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER,
                DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION,
                COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE,
                LONE_VARIABLE_HAS_NO_COEFFICIENT,
                SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS,
                ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS
        );

        for (String code : allNineCodes) {
            assertTrue(verifier.isSupportedMisconception(code), "Expected supported code: " + code);
            for (int i = 0; i < 25; i++) {
                VerifiedMathProblem problem = generator.generate(code);

                assertNotNull(problem.getVerifiedCorrectAnswer());
                assertNotNull(problem.getPrimaryMisconceptionAnswer());
                assertFalse(problem.getValidMisconceptionAnswers().isEmpty());
                assertEquals(3, problem.getStudentMisconceptionAnswers().size());

                assertTrue(
                        verifier.isCorrectAnswer(code, problem.getProblemExpression(), problem.getVerifiedCorrectAnswer()),
                        "Generated correct answer failed verification for " + code + ": " + problem.getProblemExpression()
                );

                for (String studentAnswer : problem.getStudentMisconceptionAnswers().values()) {
                    assertFalse(
                            verifier.isCorrectAnswer(code, problem.getProblemExpression(), studentAnswer),
                            "Student answer must not equal correct answer for " + code + ": " + problem.getProblemExpression()
                    );
                    assertTrue(
                            verifier.isValidMisconceptionAnswer(code, problem.getProblemExpression(), studentAnswer),
                            "Student answer must match misconception " + code + ": " + studentAnswer
                    );
                }
            }
        }
    }
}
