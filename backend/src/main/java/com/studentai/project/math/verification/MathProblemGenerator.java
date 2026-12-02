package com.studentai.project.math.verification;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.List;
import java.util.Random;

import static com.studentai.project.math.verification.MathProblemVerifier.*;

/**
 * Deterministic grade-appropriate math problem generator for Fractions (5 misconceptions)
 * and Combining Like Terms (4 misconceptions).
 *
 * Every generated problem is verified through MathProblemVerifier before being returned.
 */
@Component
public class MathProblemGenerator {

    private final MathProblemVerifier verifier;
    private final Random random;

    @Autowired
    public MathProblemGenerator(MathProblemVerifier verifier) {
        this(verifier, new SecureRandom());
    }

    public MathProblemGenerator(MathProblemVerifier verifier, Random random) {
        this.verifier = verifier;
        this.random = random;
    }

    public VerifiedMathProblem generate(String misconceptionCode) {
        if (misconceptionCode == null || misconceptionCode.isBlank()) {
            throw new IllegalArgumentException("Misconception code must not be null or blank.");
        }
        String code = misconceptionCode.trim().toUpperCase();
        String expression = switch (code) {
            case ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY -> generateUnlikeFractionAddition();
            case LARGER_DENOMINATOR_MEANS_LARGER_FRACTION -> generateFractionComparison();
            case FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE -> generateImproperFractionSum();
            case MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER -> generateProperFractionMultiplication();
            case DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION -> generateUnlikeFractionAddition();
            case COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE -> generateUnlikeTermsExpression();
            case LONE_VARIABLE_HAS_NO_COEFFICIENT -> generateLoneVariableExpression();
            case SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS -> generateSubtractingLikeTermsExpression();
            case ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS -> generateAddingExponentsExpression();
            default -> throw new IllegalArgumentException("Unsupported misconception code: '" + misconceptionCode + "'");
        };

        return verifier.verify(code, expression);
    }

    // =========================================================================
    // FRACTIONS GENERATORS
    // =========================================================================

    private String generateUnlikeFractionAddition() {
        List<int[]> denominators = List.of(
                new int[]{2, 3}, new int[]{2, 5}, new int[]{3, 4}, new int[]{3, 5},
                new int[]{2, 4}, new int[]{4, 6}, new int[]{3, 6}, new int[]{2, 6},
                new int[]{4, 5}, new int[]{5, 6}, new int[]{3, 8}, new int[]{4, 8}
        );
        int[] pair = denominators.get(random.nextInt(denominators.size()));
        int b = pair[0];
        int d = pair[1];
        if (random.nextBoolean()) {
            int tmp = b;
            b = d;
            d = tmp;
        }
        int a = 1 + random.nextInt(b - 1);
        int c = 1 + random.nextInt(d - 1);
        return a + "/" + b + " + " + c + "/" + d;
    }

    private String generateFractionComparison() {
        // Same numerator with distinct denominators guarantees the larger denominator is strictly smaller.
        int[] baseDenoms = {3, 4, 5, 6, 8, 9, 10, 12};
        int smallDen = baseDenoms[random.nextInt(4)]; // 3, 4, 5, or 6
        int largeDen = baseDenoms[4 + random.nextInt(4)]; // 8, 9, 10, or 12
        int num = 1 + random.nextInt(Math.min(3, smallDen - 1));
        if (random.nextBoolean()) {
            return num + "/" + smallDen + " vs " + num + "/" + largeDen;
        }
        return num + "/" + largeDen + " vs " + num + "/" + smallDen;
    }

    private String generateImproperFractionSum() {
        int[] denoms = {4, 5, 6, 8};
        int d = denoms[random.nextInt(denoms.length)];
        // Pick proper numerators a, c < d such that d < a + c < 2d
        int a = (d / 2) + 1 + random.nextInt(Math.max(1, d - (d / 2) - 1));
        if (a >= d) a = d - 1;
        int minC = (d - a) + 1;
        int maxC = d - 1;
        int c = minC + (maxC > minC ? random.nextInt(maxC - minC + 1) : 0);
        return a + "/" + d + " + " + c + "/" + d;
    }

    private String generateProperFractionMultiplication() {
        int[] denoms = {2, 3, 4, 5, 6};
        int b = denoms[random.nextInt(denoms.length)];
        int d = denoms[random.nextInt(denoms.length)];
        int a = 1 + random.nextInt(b - 1);
        int c = 1 + random.nextInt(d - 1);
        return a + "/" + b + " * " + c + "/" + d;
    }

    // =========================================================================
    // COMBINING LIKE TERMS GENERATORS
    // =========================================================================

    private String generateUnlikeTermsExpression() {
        // Pattern: ax + by + cx + k (all positive coefficients >= 2, ensuring 3 distinct unlike-term strategies)
        char v1 = random.nextBoolean() ? 'x' : 'a';
        char v2 = (v1 == 'x') ? 'y' : 'b';
        int a = 2 + random.nextInt(5); // 2..6
        int b = 2 + random.nextInt(5); // 2..6
        int c = 2 + random.nextInt(5); // 2..6
        int k = 2 + random.nextInt(6); // 2..7
        return a + "" + v1 + " + " + b + "" + v2 + " + " + c + "" + v1 + " + " + k;
    }

    private String generateLoneVariableExpression() {
        char v = random.nextBoolean() ? 'x' : 'n';
        int a = 2 + random.nextInt(6); // 2..7
        int k = 1 + random.nextInt(7); // 1..7
        boolean subtractBare = random.nextBoolean();
        if (subtractBare) {
            return a + "" + v + " - " + v + " + " + k;
        }
        return a + "" + v + " + " + v + " + " + k;
    }

    private String generateSubtractingLikeTermsExpression() {
        char v = random.nextBoolean() ? 'x' : 'm';
        if (random.nextBoolean()) {
            // Pattern: ax - bx + cx + k (triggers both grouped-subtraction and ignored-minus errors)
            int a = 5 + random.nextInt(5); // 5..9
            int b = 2 + random.nextInt(3); // 2..4
            int c = 1 + random.nextInt(4); // 1..4
            int k = 2 + random.nextInt(6); // 2..7
            return a + "" + v + " - " + b + "" + v + " + " + c + "" + v + " + " + k;
        } else {
            // Pattern: ax - bx + k where b > a (triggers negative result -> dropped sign + ignored minus)
            int a = 2 + random.nextInt(4); // 2..5
            int b = a + 2 + random.nextInt(4); // a+2 .. a+5
            int k = 1 + random.nextInt(6); // 1..6
            return a + "" + v + " - " + b + "" + v + " + " + k;
        }
    }

    private String generateAddingExponentsExpression() {
        char v = random.nextBoolean() ? 'x' : 'y';
        int a = 2 + random.nextInt(5); // 2..6
        int b = 2 + random.nextInt(5); // 2..6
        int k = 1 + random.nextInt(7); // 1..7
        if (random.nextBoolean()) {
            return a + "" + v + " + " + b + "" + v + " + " + k;
        }
        char v2 = (v == 'x') ? 'y' : 'x';
        int c = 2 + random.nextInt(4);
        return a + "" + v + " + " + b + "" + v + " + " + c + "" + v2;
    }
}
