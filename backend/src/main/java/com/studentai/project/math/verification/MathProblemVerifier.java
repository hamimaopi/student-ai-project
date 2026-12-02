package com.studentai.project.math.verification;

import com.studentai.project.math.verification.AlgebraicExpression.RawTerm;
import com.studentai.project.math.verification.AlgebraicExpression.TermKey;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic mathematical verification engine for Fractions (5 misconceptions)
 * and Combining Like Terms (4 misconceptions).
 *
 * Guarantees:
 * - Zero floating-point arithmetic.
 * - Zero LLM / AI involvement.
 * - Strict rejection of unsupported or malformed expressions.
 * - Every misconception-based answer is mathematically distinct from the correct answer
 *   and strictly represents the selected misconception.
 */
@Component
public class MathProblemVerifier {

    public static final String TOPIC_FRACTIONS = "FRACTIONS";
    public static final String TOPIC_COMBINING_LIKE_TERMS = "COMBINING_LIKE_TERMS";

    // Fractions misconception codes (from V7)
    public static final String ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY = "ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY";
    public static final String LARGER_DENOMINATOR_MEANS_LARGER_FRACTION = "LARGER_DENOMINATOR_MEANS_LARGER_FRACTION";
    public static final String FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE = "FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE";
    public static final String MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER = "MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER";
    public static final String DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION = "DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION";

    // Combining Like Terms misconception codes (from V7)
    public static final String COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE = "COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE";
    public static final String LONE_VARIABLE_HAS_NO_COEFFICIENT = "LONE_VARIABLE_HAS_NO_COEFFICIENT";
    public static final String SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS = "SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS";
    public static final String ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS = "ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS";

    private static final Set<String> SUPPORTED_MISCONCEPTIONS = Set.of(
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

    private static final Pattern FRACTION_ADD_PATTERN =
            Pattern.compile("^\\s*([+-]?\\d+)\\s*/\\s*([+-]?\\d+)\\s*\\+\\s*([+-]?\\d+)\\s*/\\s*([+-]?\\d+)\\s*$");
    private static final Pattern FRACTION_MULTIPLY_PATTERN =
            Pattern.compile("^\\s*([+-]?\\d+)\\s*/\\s*([+-]?\\d+)\\s*(?:\\*|×)\\s*([+-]?\\d+)\\s*/\\s*([+-]?\\d+)\\s*$");
    private static final Pattern FRACTION_COMPARE_PATTERN =
            Pattern.compile("(?i)^\\s*([+-]?\\d+)\\s*/\\s*([+-]?\\d+)\\s*(?:vs\\.?|or|,)\\s*([+-]?\\d+)\\s*/\\s*([+-]?\\d+)\\s*$");

    public boolean isSupportedMisconception(String misconceptionCode) {
        return misconceptionCode != null && SUPPORTED_MISCONCEPTIONS.contains(misconceptionCode.trim().toUpperCase());
    }

    public VerifiedMathProblem verify(String misconceptionCode, String problemExpression) {
        if (misconceptionCode == null || misconceptionCode.isBlank()) {
            throw new IllegalArgumentException("Misconception code must not be null or blank.");
        }
        if (problemExpression == null || problemExpression.isBlank()) {
            throw new IllegalArgumentException("Problem expression must not be null or blank.");
        }

        String code = misconceptionCode.trim().toUpperCase();
        String expr = problemExpression.trim();

        return switch (code) {
            case ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY -> verifyAddingNumeratorsAndDenominatorsSeparately(expr);
            case LARGER_DENOMINATOR_MEANS_LARGER_FRACTION -> verifyLargerDenominatorMeansLargerFraction(expr);
            case FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE -> verifyFractionsMustBeLessThanOneWhole(expr);
            case MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER -> verifyMultiplyingFractionsMakesBigger(expr);
            case DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION -> verifyDenominatorsDontNeedToMatch(expr);
            case COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE -> verifyCombiningAllTermsRegardlessOfVariable(expr);
            case LONE_VARIABLE_HAS_NO_COEFFICIENT -> verifyLoneVariableHasNoCoefficient(expr);
            case SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS -> verifySignErrorsWhenSubtractingLikeTerms(expr);
            case ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS -> verifyAddingExponentsWhenCombiningLikeTerms(expr);
            default -> throw new IllegalArgumentException("Unsupported misconception code: '" + misconceptionCode + "'");
        };
    }

    public boolean isCorrectAnswer(String misconceptionCode, String problemExpression, String candidateAnswer) {
        if (candidateAnswer == null || candidateAnswer.isBlank()) {
            return false;
        }
        VerifiedMathProblem verified = verify(misconceptionCode, problemExpression);
        if (TOPIC_FRACTIONS.equals(verified.getTopicCode())) {
            ExactFraction expected = ExactFraction.parse(verified.getVerifiedCorrectAnswer());
            ExactFraction candidate = ExactFraction.parse(candidateAnswer);
            return expected.equals(candidate);
        } else {
            AlgebraicExpression expected = AlgebraicExpression.parse(verified.getVerifiedCorrectAnswer());
            AlgebraicExpression candidate = AlgebraicExpression.parse(candidateAnswer);
            return expected.isEquivalentTo(candidate);
        }
    }

    public boolean isValidMisconceptionAnswer(String misconceptionCode, String problemExpression, String candidateAnswer) {
        if (candidateAnswer == null || candidateAnswer.isBlank()) {
            return false;
        }
        VerifiedMathProblem verified = verify(misconceptionCode, problemExpression);
        if (TOPIC_FRACTIONS.equals(verified.getTopicCode())) {
            ExactFraction correct = ExactFraction.parse(verified.getVerifiedCorrectAnswer());
            ExactFraction candidate = ExactFraction.parse(candidateAnswer);
            if (candidate.equals(correct)) {
                return false;
            }
            for (String validWrong : verified.getValidMisconceptionAnswers()) {
                if (candidate.equals(ExactFraction.parse(validWrong))) {
                    return true;
                }
            }
            return false;
        } else {
            AlgebraicExpression correct = AlgebraicExpression.parse(verified.getVerifiedCorrectAnswer());
            AlgebraicExpression candidate = AlgebraicExpression.parse(candidateAnswer);
            if (candidate.isEquivalentTo(correct)) {
                return false;
            }
            for (String validWrong : verified.getValidMisconceptionAnswers()) {
                if (candidate.isEquivalentTo(AlgebraicExpression.parse(validWrong))) {
                    return true;
                }
            }
            return false;
        }
    }

    // =========================================================================
    // FRACTIONS VERIFIERS (5 Misconceptions)
    // =========================================================================

    private VerifiedMathProblem verifyAddingNumeratorsAndDenominatorsSeparately(String expr) {
        RawFractionPair pair = parseFractionPair(FRACTION_ADD_PATTERN, expr, "fraction addition");
        requirePositiveProperUnlikeFractions(pair, expr);

        ExactFraction f1 = ExactFraction.of(pair.a, pair.b);
        ExactFraction f2 = ExactFraction.of(pair.c, pair.d);
        ExactFraction correct = f1.add(f2);

        // Misconception #1: add numerators AND denominators straight across: (a+c)/(b+d)
        ExactFraction buggy = ExactFraction.of(pair.a.add(pair.c), pair.b.add(pair.d));
        if (buggy.equals(correct)) {
            throw new IllegalArgumentException("Misconception answer accidentally equals correct answer for: " + expr);
        }

        // Distinguishability check against Misconception #5 (keeping either denominator)
        ExactFraction keepFirst = ExactFraction.of(pair.a.add(pair.c), pair.b);
        ExactFraction keepSecond = ExactFraction.of(pair.a.add(pair.c), pair.d);
        if (buggy.equals(keepFirst) || buggy.equals(keepSecond)) {
            throw new IllegalArgumentException("Misconception #1 answer must be distinguishable from Misconception #5 for: " + expr);
        }

        String normalizedExpr = pair.a + "/" + pair.b + " + " + pair.c + "/" + pair.d;
        List<String> validWrong = List.of(buggy.toDisplayString());

        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_FRACTIONS)
                .misconceptionCode(ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY)
                .problemExpression(normalizedExpr)
                .problemPrompt("Compute: " + normalizedExpr)
                .verifiedCorrectAnswer(correct.toDisplayString())
                .primaryMisconceptionAnswer(validWrong.get(0))
                .validMisconceptionAnswers(validWrong)
                .studentMisconceptionAnswers(assignStudentAnswers(validWrong))
                .build();
    }

    private VerifiedMathProblem verifyLargerDenominatorMeansLargerFraction(String expr) {
        RawFractionPair pair = parseFractionPair(FRACTION_COMPARE_PATTERN, expr, "fraction comparison");
        requirePositiveDenominators(pair, expr);
        if (pair.a.signum() <= 0 || pair.c.signum() <= 0) {
            throw new IllegalArgumentException("Fraction comparison requires positive fractions: " + expr);
        }
        if (pair.b.equals(pair.d)) {
            throw new IllegalArgumentException("Fractions must have different denominators for larger-denominator misconception: " + expr);
        }

        ExactFraction f1 = ExactFraction.of(pair.a, pair.b);
        ExactFraction f2 = ExactFraction.of(pair.c, pair.d);
        if (f1.equals(f2)) {
            throw new IllegalArgumentException("Compared fractions must not be equal: " + expr);
        }

        ExactFraction correctLarger = f1.compareTo(f2) > 0 ? f1 : f2;
        ExactFraction largerDenomChoice = pair.b.compareTo(pair.d) > 0 ? f1 : f2;

        // Guard against accidental equality (e.g., 1/2 vs 5/6 where larger denominator IS actually larger!)
        if (largerDenomChoice.equals(correctLarger)) {
            throw new IllegalArgumentException(
                    "Invalid problem for LARGER_DENOMINATOR_MEANS_LARGER_FRACTION: the fraction with the larger denominator is actually larger (" + expr + ").");
        }

        String normalizedExpr = pair.a + "/" + pair.b + " vs " + pair.c + "/" + pair.d;
        List<String> validWrong = List.of(largerDenomChoice.toDisplayString());

        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_FRACTIONS)
                .misconceptionCode(LARGER_DENOMINATOR_MEANS_LARGER_FRACTION)
                .problemExpression(normalizedExpr)
                .problemPrompt("Which fraction is larger: " + pair.a + "/" + pair.b + " or " + pair.c + "/" + pair.d + "?")
                .verifiedCorrectAnswer(correctLarger.toDisplayString())
                .primaryMisconceptionAnswer(validWrong.get(0))
                .validMisconceptionAnswers(validWrong)
                .studentMisconceptionAnswers(assignStudentAnswers(validWrong))
                .build();
    }

    private VerifiedMathProblem verifyFractionsMustBeLessThanOneWhole(String expr) {
        RawFractionPair pair = parseFractionPair(FRACTION_ADD_PATTERN, expr, "improper fraction addition");
        requirePositiveDenominators(pair, expr);
        if (pair.a.signum() <= 0 || pair.c.signum() <= 0) {
            throw new IllegalArgumentException("Fractions must be positive: " + expr);
        }
        if (!pair.b.equals(pair.d)) {
            throw new IllegalArgumentException("Use matching denominators to isolate improper-fraction misconception: " + expr);
        }
        if (pair.a.compareTo(pair.b) >= 0 || pair.c.compareTo(pair.d) >= 0) {
            throw new IllegalArgumentException("Addends should be proper fractions that combine to exceed one whole: " + expr);
        }

        ExactFraction f1 = ExactFraction.of(pair.a, pair.b);
        ExactFraction f2 = ExactFraction.of(pair.c, pair.d);
        ExactFraction correct = f1.add(f2);
        if (!correct.isImproper()) {
            throw new IllegalArgumentException(
                    "Sum must be an improper fraction strictly greater than 1 (not a whole number): " + expr + " = " + correct);
        }

        // Misconception: believes fractions cannot exceed 1 whole (inverts numerator/denominator to stay < 1, or caps at 1)
        BigInteger sumNum = pair.a.add(pair.c);
        ExactFraction invertedProper = ExactFraction.of(pair.b, sumNum); // strictly < 1
        ExactFraction cappedAtOne = ExactFraction.ONE;

        LinkedHashSet<String> validWrong = new LinkedHashSet<>();
        if (!invertedProper.equals(correct) && invertedProper.isProper()) {
            validWrong.add(invertedProper.toDisplayString());
        }
        if (!cappedAtOne.equals(correct)) {
            validWrong.add(cappedAtOne.toDisplayString());
        }
        if (validWrong.isEmpty()) {
            throw new IllegalArgumentException("Could not produce distinct misconception answer for: " + expr);
        }

        String normalizedExpr = pair.a + "/" + pair.b + " + " + pair.c + "/" + pair.d;
        List<String> wrongList = List.copyOf(validWrong);

        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_FRACTIONS)
                .misconceptionCode(FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE)
                .problemExpression(normalizedExpr)
                .problemPrompt("Compute and simplify: " + normalizedExpr)
                .verifiedCorrectAnswer(correct.toDisplayString())
                .primaryMisconceptionAnswer(wrongList.get(0))
                .validMisconceptionAnswers(wrongList)
                .studentMisconceptionAnswers(assignStudentAnswers(wrongList))
                .build();
    }

    private VerifiedMathProblem verifyMultiplyingFractionsMakesBigger(String expr) {
        RawFractionPair pair = parseFractionPair(FRACTION_MULTIPLY_PATTERN, expr, "fraction multiplication");
        requirePositiveDenominators(pair, expr);
        if (pair.a.signum() <= 0 || pair.c.signum() <= 0
                || pair.a.compareTo(pair.b) >= 0 || pair.c.compareTo(pair.d) >= 0) {
            throw new IllegalArgumentException(
                    "Both factors must be positive proper fractions (< 1) so the product is smaller than each factor: " + expr);
        }

        ExactFraction f1 = ExactFraction.of(pair.a, pair.b);
        ExactFraction f2 = ExactFraction.of(pair.c, pair.d);
        ExactFraction correct = f1.multiply(f2);
        if (correct.compareTo(f1) >= 0 || correct.compareTo(f2) >= 0) {
            throw new IllegalArgumentException("Product must be strictly smaller than both factors: " + expr);
        }

        // Misconception strategies that produce a strictly LARGER value than the factors:
        // 1. Adding the fractions instead of multiplying (expecting multiplication to grow quantities)
        // 2. Dividing f1 by f2 (multiplying by reciprocal of f2 > 1, making result > f1)
        // 3. Dividing f2 by f1 (making result > f2)
        LinkedHashSet<String> validWrong = new LinkedHashSet<>();
        ExactFraction sumInstead = f1.add(f2);
        if (sumInstead.compareTo(f1) > 0 && sumInstead.compareTo(f2) > 0 && !sumInstead.equals(correct)) {
            validWrong.add(sumInstead.toDisplayString());
        }
        ExactFraction div1By2 = f1.divide(f2);
        if (div1By2.compareTo(f1) > 0 && !div1By2.equals(correct)) {
            validWrong.add(div1By2.toDisplayString());
        }
        ExactFraction div2By1 = f2.divide(f1);
        if (div2By1.compareTo(f2) > 0 && !div2By1.equals(correct)) {
            validWrong.add(div2By1.toDisplayString());
        }
        if (validWrong.isEmpty()) {
            throw new IllegalArgumentException("Could not produce distinct misconception answer for: " + expr);
        }

        String normalizedExpr = pair.a + "/" + pair.b + " * " + pair.c + "/" + pair.d;
        List<String> wrongList = List.copyOf(validWrong);

        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_FRACTIONS)
                .misconceptionCode(MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER)
                .problemExpression(normalizedExpr)
                .problemPrompt("Multiply and simplify: " + pair.a + "/" + pair.b + " × " + pair.c + "/" + pair.d)
                .verifiedCorrectAnswer(correct.toDisplayString())
                .primaryMisconceptionAnswer(wrongList.get(0))
                .validMisconceptionAnswers(wrongList)
                .studentMisconceptionAnswers(assignStudentAnswers(wrongList))
                .build();
    }

    private VerifiedMathProblem verifyDenominatorsDontNeedToMatch(String expr) {
        RawFractionPair pair = parseFractionPair(FRACTION_ADD_PATTERN, expr, "unlike-denominator fraction addition");
        requirePositiveProperUnlikeFractions(pair, expr);

        ExactFraction f1 = ExactFraction.of(pair.a, pair.b);
        ExactFraction f2 = ExactFraction.of(pair.c, pair.d);
        ExactFraction correct = f1.add(f2);

        // Misconception #1's result (must NOT overlap with Misconception #5!)
        ExactFraction misconception1Result = ExactFraction.of(pair.a.add(pair.c), pair.b.add(pair.d));

        // Misconception #5: adds numerators while keeping ONE existing denominator (larger first, then smaller)
        BigInteger largerDen = pair.b.max(pair.d);
        BigInteger smallerDen = pair.b.min(pair.d);
        ExactFraction keepLarger = ExactFraction.of(pair.a.add(pair.c), largerDen);
        ExactFraction keepSmaller = ExactFraction.of(pair.a.add(pair.c), smallerDen);

        LinkedHashSet<String> validWrong = new LinkedHashSet<>();
        if (!keepLarger.equals(correct) && !keepLarger.equals(misconception1Result)) {
            validWrong.add(keepLarger.toDisplayString());
        }
        if (!keepSmaller.equals(correct) && !keepSmaller.equals(misconception1Result)) {
            validWrong.add(keepSmaller.toDisplayString());
        }
        if (validWrong.isEmpty()) {
            throw new IllegalArgumentException(
                    "Could not produce misconception answer distinct from both correct answer and Misconception #1 for: " + expr);
        }

        String normalizedExpr = pair.a + "/" + pair.b + " + " + pair.c + "/" + pair.d;
        List<String> wrongList = List.copyOf(validWrong);

        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_FRACTIONS)
                .misconceptionCode(DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION)
                .problemExpression(normalizedExpr)
                .problemPrompt("Compute: " + normalizedExpr)
                .verifiedCorrectAnswer(correct.toDisplayString())
                .primaryMisconceptionAnswer(wrongList.get(0))
                .validMisconceptionAnswers(wrongList)
                .studentMisconceptionAnswers(assignStudentAnswers(wrongList))
                .build();
    }

    // =========================================================================
    // COMBINING LIKE TERMS VERIFIERS (4 Misconceptions)
    // =========================================================================

    private VerifiedMathProblem verifyCombiningAllTermsRegardlessOfVariable(String expr) {
        AlgebraicExpression.parseRawTerms(expr); // validates strict syntax
        AlgebraicExpression correct = AlgebraicExpression.parse(expr);

        if (correct.getTerms().size() < 2) {
            throw new IllegalArgumentException(
                    "Expression must simplify to at least 2 unlike terms for COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE: " + expr);
        }

        List<TermKey> varKeys = correct.getTerms().keySet().stream()
                .filter(k -> !k.isConstant())
                .toList();
        if (varKeys.isEmpty()) {
            throw new IllegalArgumentException("Expression must contain at least one variable term: " + expr);
        }
        BigInteger constantVal = correct.getTerms().getOrDefault(TermKey.CONSTANT, BigInteger.ZERO);
        boolean hasConstant = !constantVal.equals(BigInteger.ZERO);

        LinkedHashSet<String> validWrong = new LinkedHashSet<>();

        // Strategy 1 (Matty style): Combine unlike variable terms into compound variable term, keep constant separate
        if (varKeys.size() >= 2) {
            BigInteger varSum = varKeys.stream()
                    .map(k -> correct.getTerms().get(k))
                    .reduce(BigInteger.ZERO, BigInteger::add);
            if (!varSum.equals(BigInteger.ZERO)) {
                TreeMap<TermKey, BigInteger> mergedVars = new TreeMap<>();
                mergedVars.put(TermKey.unionVariables(varKeys), varSum);
                if (hasConstant) {
                    mergedVars.put(TermKey.CONSTANT, constantVal);
                }
                AlgebraicExpression candidate = AlgebraicExpression.fromTermMap(mergedVars);
                if (!candidate.isEquivalentTo(correct)) {
                    validWrong.add(candidate.toCanonicalString());
                }
            }
        }

        // Strategy 2 (Melinda style): Combine standalone constant into the last variable term
        if (hasConstant) {
            TermKey lastVar = varKeys.get(varKeys.size() - 1);
            TreeMap<TermKey, BigInteger> mergedConst = new TreeMap<>(correct.getTerms());
            mergedConst.remove(TermKey.CONSTANT);
            mergedConst.merge(lastVar, constantVal, BigInteger::add);
            AlgebraicExpression candidate = AlgebraicExpression.fromTermMap(mergedConst);
            if (!candidate.isZero() && !candidate.isEquivalentTo(correct)) {
                validWrong.add(candidate.toCanonicalString());
            }
        }

        // Strategy 3 (Toby style): Collapse ALL terms (variables + constant) into one combined term
        BigInteger totalSum = correct.getTerms().values().stream()
                .reduce(BigInteger.ZERO, BigInteger::add);
        if (!totalSum.equals(BigInteger.ZERO)) {
            TreeMap<TermKey, BigInteger> allInOne = new TreeMap<>();
            allInOne.put(TermKey.unionVariables(varKeys), totalSum);
            AlgebraicExpression candidate = AlgebraicExpression.fromTermMap(allInOne);
            if (!candidate.isEquivalentTo(correct)) {
                validWrong.add(candidate.toCanonicalString());
            }
        }

        if (validWrong.isEmpty()) {
            throw new IllegalArgumentException(
                    "Could not produce non-equivalent unlike-term misconception answer for: " + expr);
        }

        List<String> wrongList = List.copyOf(validWrong);
        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_COMBINING_LIKE_TERMS)
                .misconceptionCode(COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE)
                .problemExpression(expr)
                .problemPrompt("Simplify: " + expr)
                .verifiedCorrectAnswer(correct.toCanonicalString())
                .primaryMisconceptionAnswer(wrongList.get(0))
                .validMisconceptionAnswers(wrongList)
                .studentMisconceptionAnswers(assignStudentAnswers(wrongList))
                .build();
    }

    private VerifiedMathProblem verifyLoneVariableHasNoCoefficient(String expr) {
        List<RawTerm> rawTerms = AlgebraicExpression.parseRawTerms(expr);
        boolean hasBareVariable = rawTerms.stream()
                .anyMatch(t -> !t.key().isConstant() && !t.explicitCoefficient());
        if (!hasBareVariable) {
            throw new IllegalArgumentException(
                    "Expression must contain at least one bare variable (e.g., x or -x) for LONE_VARIABLE_HAS_NO_COEFFICIENT: " + expr);
        }

        AlgebraicExpression correct = AlgebraicExpression.parse(expr);

        // Misconception: treats any bare variable (no written coefficient) as coefficient 0 instead of 1
        TreeMap<TermKey, BigInteger> zeroedBareMap = new TreeMap<>();
        for (RawTerm term : rawTerms) {
            if (!term.key().isConstant() && !term.explicitCoefficient()) {
                continue; // treated as 0
            }
            zeroedBareMap.merge(term.key(), term.signedCoefficient(), BigInteger::add);
        }
        AlgebraicExpression wrong = AlgebraicExpression.fromTermMap(zeroedBareMap);

        if (wrong.isEquivalentTo(correct)) {
            throw new IllegalArgumentException(
                    "Misconception answer accidentally equals correct answer (e.g., +x and -x cancelled) for: " + expr);
        }

        List<String> wrongList = List.of(wrong.toCanonicalString());
        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_COMBINING_LIKE_TERMS)
                .misconceptionCode(LONE_VARIABLE_HAS_NO_COEFFICIENT)
                .problemExpression(expr)
                .problemPrompt("Simplify: " + expr)
                .verifiedCorrectAnswer(correct.toCanonicalString())
                .primaryMisconceptionAnswer(wrongList.get(0))
                .validMisconceptionAnswers(wrongList)
                .studentMisconceptionAnswers(assignStudentAnswers(wrongList))
                .build();
    }

    private VerifiedMathProblem verifySignErrorsWhenSubtractingLikeTerms(String expr) {
        List<RawTerm> rawTerms = AlgebraicExpression.parseRawTerms(expr);

        // Count occurrences per variable TermKey and confirm at least one subtracted like variable term
        Map<TermKey, Integer> varCounts = new HashMap<>();
        Set<TermKey> subtractedVarKeys = new HashSet<>();
        for (RawTerm t : rawTerms) {
            if (!t.key().isConstant()) {
                varCounts.merge(t.key(), 1, Integer::sum);
                if (t.sign() < 0) {
                    subtractedVarKeys.add(t.key());
                }
            }
        }
        boolean hasSubtractedLikeTerm = subtractedVarKeys.stream()
                .anyMatch(k -> varCounts.getOrDefault(k, 0) >= 2);
        if (!hasSubtractedLikeTerm) {
            throw new IllegalArgumentException(
                    "Expression must contain subtraction of like variable terms for SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS: " + expr);
        }

        AlgebraicExpression correct = AlgebraicExpression.parse(expr);
        LinkedHashSet<String> validWrong = new LinkedHashSet<>();

        // Strategy 1: Subtracting a group after minus (e.g., 7x - 3x + 2x -> 7x - (3x + 2x) = 2x)
        TreeMap<TermKey, BigInteger> groupedSubMap = new TreeMap<>();
        Set<TermKey> seenMinusForKey = new HashSet<>();
        for (RawTerm t : rawTerms) {
            BigInteger coeff = t.signedCoefficient();
            if (!t.key().isConstant() && varCounts.getOrDefault(t.key(), 0) >= 2) {
                if (t.sign() < 0) {
                    seenMinusForKey.add(t.key());
                } else if (seenMinusForKey.contains(t.key())) {
                    coeff = coeff.negate(); // misapplies earlier minus sign to following '+' like term
                }
            }
            groupedSubMap.merge(t.key(), coeff, BigInteger::add);
        }
        AlgebraicExpression groupedSubExpr = AlgebraicExpression.fromTermMap(groupedSubMap);
        if (!groupedSubExpr.isEquivalentTo(correct)) {
            validWrong.add(groupedSubExpr.toCanonicalString());
        }

        // Strategy 2: Dropping negative sign on negative combined like variable coefficients (e.g., 5x - 8x + 4 -> 3x + 4)
        TreeMap<TermKey, BigInteger> droppedSignMap = new TreeMap<>();
        for (Map.Entry<TermKey, BigInteger> e : correct.getTerms().entrySet()) {
            BigInteger val = e.getValue();
            if (!e.getKey().isConstant() && subtractedVarKeys.contains(e.getKey()) && val.signum() < 0) {
                val = val.abs();
            }
            droppedSignMap.put(e.getKey(), val);
        }
        AlgebraicExpression droppedSignExpr = AlgebraicExpression.fromTermMap(droppedSignMap);
        if (!droppedSignExpr.isEquivalentTo(correct)) {
            validWrong.add(droppedSignExpr.toCanonicalString());
        }

        // Strategy 3: Ignoring minus signs on subtracted like variable terms (adding magnitudes instead of subtracting)
        TreeMap<TermKey, BigInteger> ignoredMinusMap = new TreeMap<>();
        for (RawTerm t : rawTerms) {
            BigInteger coeff = t.signedCoefficient();
            if (!t.key().isConstant() && varCounts.getOrDefault(t.key(), 0) >= 2 && t.sign() < 0) {
                coeff = t.unsignedCoefficient();
            }
            ignoredMinusMap.merge(t.key(), coeff, BigInteger::add);
        }
        AlgebraicExpression ignoredMinusExpr = AlgebraicExpression.fromTermMap(ignoredMinusMap);
        if (!ignoredMinusExpr.isEquivalentTo(correct)) {
            validWrong.add(ignoredMinusExpr.toCanonicalString());
        }

        if (validWrong.isEmpty()) {
            throw new IllegalArgumentException(
                    "Could not produce distinct sign-error misconception answer for: " + expr);
        }

        List<String> wrongList = List.copyOf(validWrong);
        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_COMBINING_LIKE_TERMS)
                .misconceptionCode(SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS)
                .problemExpression(expr)
                .problemPrompt("Simplify: " + expr)
                .verifiedCorrectAnswer(correct.toCanonicalString())
                .primaryMisconceptionAnswer(wrongList.get(0))
                .validMisconceptionAnswers(wrongList)
                .studentMisconceptionAnswers(assignStudentAnswers(wrongList))
                .build();
    }

    private VerifiedMathProblem verifyAddingExponentsWhenCombiningLikeTerms(String expr) {
        List<RawTerm> rawTerms = AlgebraicExpression.parseRawTerms(expr);

        Map<TermKey, List<RawTerm>> grouped = new LinkedHashMap<>();
        for (RawTerm t : rawTerms) {
            grouped.computeIfAbsent(t.key(), k -> new ArrayList<>()).add(t);
        }

        boolean hasRepeatedVariableTerm = grouped.entrySet().stream()
                .anyMatch(e -> !e.getKey().isConstant() && e.getValue().size() >= 2);
        if (!hasRepeatedVariableTerm) {
            throw new IllegalArgumentException(
                    "Expression must contain at least two like variable terms for ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS: " + expr);
        }

        AlgebraicExpression correct = AlgebraicExpression.parse(expr);

        // Misconception: adds exponents across combined like variable terms (e.g., 2x + 3x -> 5x^2; 2x^2 + 3x^2 -> 5x^4)
        TreeMap<TermKey, BigInteger> addedExpMap = new TreeMap<>();
        for (Map.Entry<TermKey, List<RawTerm>> entry : grouped.entrySet()) {
            TermKey key = entry.getKey();
            List<RawTerm> group = entry.getValue();
            BigInteger sumCoeff = group.stream()
                    .map(RawTerm::signedCoefficient)
                    .reduce(BigInteger.ZERO, BigInteger::add);
            if (sumCoeff.equals(BigInteger.ZERO)) {
                continue;
            }
            TermKey targetKey = (!key.isConstant() && group.size() >= 2)
                    ? key.scaleExponentsByCount(group.size())
                    : key;
            addedExpMap.merge(targetKey, sumCoeff, BigInteger::add);
        }

        AlgebraicExpression wrong = AlgebraicExpression.fromTermMap(addedExpMap);
        if (wrong.isEquivalentTo(correct)) {
            throw new IllegalArgumentException(
                    "Misconception answer accidentally equals correct answer (like terms cancelled to 0) for: " + expr);
        }

        List<String> wrongList = List.of(wrong.toCanonicalString());
        return VerifiedMathProblem.builder()
                .topicCode(TOPIC_COMBINING_LIKE_TERMS)
                .misconceptionCode(ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS)
                .problemExpression(expr)
                .problemPrompt("Simplify: " + expr)
                .verifiedCorrectAnswer(correct.toCanonicalString())
                .primaryMisconceptionAnswer(wrongList.get(0))
                .validMisconceptionAnswers(wrongList)
                .studentMisconceptionAnswers(assignStudentAnswers(wrongList))
                .build();
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private record RawFractionPair(BigInteger a, BigInteger b, BigInteger c, BigInteger d) {}

    private RawFractionPair parseFractionPair(Pattern pattern, String expr, String expectedFormat) {
        Matcher m = pattern.matcher(expr);
        if (!m.matches()) {
            throw new IllegalArgumentException("Unsupported or malformed " + expectedFormat + " expression: '" + expr + "'");
        }
        return new RawFractionPair(
                new BigInteger(m.group(1)),
                new BigInteger(m.group(2)),
                new BigInteger(m.group(3)),
                new BigInteger(m.group(4))
        );
    }

    private void requirePositiveDenominators(RawFractionPair pair, String expr) {
        if (pair.b.signum() <= 0 || pair.d.signum() <= 0) {
            throw new IllegalArgumentException("Denominators must be strictly positive in: '" + expr + "'");
        }
    }

    private void requirePositiveProperUnlikeFractions(RawFractionPair pair, String expr) {
        requirePositiveDenominators(pair, expr);
        if (pair.a.signum() <= 0 || pair.c.signum() <= 0) {
            throw new IllegalArgumentException("Numerators must be positive in: '" + expr + "'");
        }
        if (pair.a.compareTo(pair.b) >= 0 || pair.c.compareTo(pair.d) >= 0) {
            throw new IllegalArgumentException("Both fractions must be proper fractions (< 1) in: '" + expr + "'");
        }
        if (pair.b.equals(pair.d)) {
            throw new IllegalArgumentException("Fractions must have unlike denominators in: '" + expr + "'");
        }
    }

    private Map<String, String> assignStudentAnswers(List<String> validWrong) {
        Map<String, String> map = new LinkedHashMap<>();
        if (validWrong.size() >= 3) {
            map.put("Matty", validWrong.get(0));
            map.put("Melinda", validWrong.get(1));
            map.put("Toby", validWrong.get(2));
        } else if (validWrong.size() == 2) {
            map.put("Matty", validWrong.get(0));
            map.put("Melinda", validWrong.get(0));
            map.put("Toby", validWrong.get(1));
        } else {
            map.put("Matty", validWrong.get(0));
            map.put("Melinda", validWrong.get(0));
            map.put("Toby", validWrong.get(0));
        }
        return Collections.unmodifiableMap(map);
    }
}
