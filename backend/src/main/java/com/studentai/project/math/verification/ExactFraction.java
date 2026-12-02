package com.studentai.project.math.verification;

import java.math.BigInteger;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Immutable exact rational number backed by BigInteger arithmetic.
 * Always normalized with a strictly positive denominator and reduced by GCD.
 * Zero floating-point arithmetic is used anywhere in this class.
 */
public final class ExactFraction implements Comparable<ExactFraction> {

    public static final ExactFraction ZERO = new ExactFraction(BigInteger.ZERO, BigInteger.ONE);
    public static final ExactFraction ONE = new ExactFraction(BigInteger.ONE, BigInteger.ONE);

    private static final Pattern INTEGER_PATTERN = Pattern.compile("^([+-]?\\d+)$");
    private static final Pattern FRACTION_PATTERN = Pattern.compile("^([+-]?\\d+)\\s*/\\s*([+-]?\\d+)$");
    private static final Pattern MIXED_PATTERN = Pattern.compile("^([+-]?)(\\d+)\\s+(\\d+)\\s*/\\s*(\\d+)$");

    private final BigInteger numerator;
    private final BigInteger denominator;

    private ExactFraction(BigInteger numerator, BigInteger denominator) {
        if (numerator == null || denominator == null) {
            throw new IllegalArgumentException("Numerator and denominator must not be null.");
        }
        if (denominator.equals(BigInteger.ZERO)) {
            throw new IllegalArgumentException("Denominator cannot be zero.");
        }

        if (numerator.equals(BigInteger.ZERO)) {
            this.numerator = BigInteger.ZERO;
            this.denominator = BigInteger.ONE;
            return;
        }

        BigInteger num = numerator;
        BigInteger den = denominator;
        if (den.signum() < 0) {
            num = num.negate();
            den = den.negate();
        }

        BigInteger gcd = num.abs().gcd(den);
        this.numerator = num.divide(gcd);
        this.denominator = den.divide(gcd);
    }

    public static ExactFraction of(long numerator, long denominator) {
        return new ExactFraction(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator));
    }

    public static ExactFraction of(BigInteger numerator, BigInteger denominator) {
        return new ExactFraction(numerator, denominator);
    }

    public static ExactFraction ofWhole(long value) {
        return new ExactFraction(BigInteger.valueOf(value), BigInteger.ONE);
    }

    /**
     * Strictly parses an integer ("3", "-2"), fraction ("3/4", "-5/6"),
     * or mixed number ("1 1/4", "-2 3/5").
     * Rejects decimals, letters, zero denominators, or malformed input.
     */
    public static ExactFraction parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Fraction string must not be null or blank.");
        }
        String trimmed = raw.trim();

        Matcher intMatcher = INTEGER_PATTERN.matcher(trimmed);
        if (intMatcher.matches()) {
            return new ExactFraction(new BigInteger(intMatcher.group(1)), BigInteger.ONE);
        }

        Matcher fracMatcher = FRACTION_PATTERN.matcher(trimmed);
        if (fracMatcher.matches()) {
            BigInteger num = new BigInteger(fracMatcher.group(1));
            BigInteger den = new BigInteger(fracMatcher.group(2));
            return new ExactFraction(num, den);
        }

        Matcher mixedMatcher = MIXED_PATTERN.matcher(trimmed);
        if (mixedMatcher.matches()) {
            boolean negative = "-".equals(mixedMatcher.group(1));
            BigInteger whole = new BigInteger(mixedMatcher.group(2));
            BigInteger partNum = new BigInteger(mixedMatcher.group(3));
            BigInteger partDen = new BigInteger(mixedMatcher.group(4));
            if (partDen.equals(BigInteger.ZERO)) {
                throw new IllegalArgumentException("Denominator cannot be zero: " + raw);
            }
            BigInteger totalNum = whole.multiply(partDen).add(partNum);
            if (negative) {
                totalNum = totalNum.negate();
            }
            return new ExactFraction(totalNum, partDen);
        }

        throw new IllegalArgumentException("Unsupported or malformed fraction expression: '" + raw + "'");
    }

    public BigInteger getNumerator() {
        return numerator;
    }

    public BigInteger getDenominator() {
        return denominator;
    }

    public ExactFraction add(ExactFraction other) {
        Objects.requireNonNull(other, "other fraction must not be null");
        BigInteger num = this.numerator.multiply(other.denominator)
                .add(other.numerator.multiply(this.denominator));
        BigInteger den = this.denominator.multiply(other.denominator);
        return new ExactFraction(num, den);
    }

    public ExactFraction subtract(ExactFraction other) {
        Objects.requireNonNull(other, "other fraction must not be null");
        BigInteger num = this.numerator.multiply(other.denominator)
                .subtract(other.numerator.multiply(this.denominator));
        BigInteger den = this.denominator.multiply(other.denominator);
        return new ExactFraction(num, den);
    }

    public ExactFraction multiply(ExactFraction other) {
        Objects.requireNonNull(other, "other fraction must not be null");
        return new ExactFraction(
                this.numerator.multiply(other.numerator),
                this.denominator.multiply(other.denominator)
        );
    }

    public ExactFraction divide(ExactFraction other) {
        Objects.requireNonNull(other, "other fraction must not be null");
        if (other.numerator.equals(BigInteger.ZERO)) {
            throw new IllegalArgumentException("Cannot divide by zero fraction.");
        }
        return new ExactFraction(
                this.numerator.multiply(other.denominator),
                this.denominator.multiply(other.numerator)
        );
    }

    public ExactFraction negate() {
        return new ExactFraction(this.numerator.negate(), this.denominator);
    }

    public ExactFraction abs() {
        return new ExactFraction(this.numerator.abs(), this.denominator);
    }

    public boolean isPositive() {
        return numerator.signum() > 0;
    }

    public boolean isNegative() {
        return numerator.signum() < 0;
    }

    public boolean isZero() {
        return numerator.signum() == 0;
    }

    public boolean isWholeNumber() {
        return denominator.equals(BigInteger.ONE);
    }

    public boolean isProper() {
        return numerator.abs().compareTo(denominator) < 0;
    }

    public boolean isImproper() {
        return numerator.abs().compareTo(denominator) > 0 && !isWholeNumber();
    }

    @Override
    public int compareTo(ExactFraction other) {
        Objects.requireNonNull(other, "other fraction must not be null");
        BigInteger lhs = this.numerator.multiply(other.denominator);
        BigInteger rhs = other.numerator.multiply(this.denominator);
        return lhs.compareTo(rhs);
    }

    public String toDisplayString() {
        if (denominator.equals(BigInteger.ONE)) {
            return numerator.toString();
        }
        return numerator + "/" + denominator;
    }

    public String toMixedString() {
        if (!isImproper()) {
            return toDisplayString();
        }
        BigInteger[] divRem = numerator.abs().divideAndRemainder(denominator);
        String sign = numerator.signum() < 0 ? "-" : "";
        return sign + divRem[0] + " " + divRem[1] + "/" + denominator;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ExactFraction that)) return false;
        return numerator.equals(that.numerator) && denominator.equals(that.denominator);
    }

    @Override
    public int hashCode() {
        return Objects.hash(numerator, denominator);
    }

    @Override
    public String toString() {
        return toDisplayString();
    }
}
