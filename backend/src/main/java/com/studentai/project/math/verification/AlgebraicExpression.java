package com.studentai.project.math.verification;

import java.math.BigInteger;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Immutable symbolic polynomial/term-map representation for Combining Like Terms.
 *
 * Supported grammar:
 *   - Sums and differences of monomial terms separated by '+' or '-'.
 *   - Optional leading '+' or '-' sign.
 *   - Each term has an optional unsigned integer coefficient and/or one or more
 *     distinct variable factors of the form [a-zA-Z] or [a-zA-Z]^[1-9][0-9]*
 *     (e.g., "3x", "-x", "5x^2", "10xy", "4").
 *   - Bare variables without an explicit numeric coefficient are treated as coefficient 1.
 *
 * Explicitly rejected (throws IllegalArgumentException):
 *   - Decimals, parentheses, '*', '/', '=', zero or negative exponents (x^0, x^-1),
 *     duplicate variable letters in one term (xx), consecutive operators (3x + - 2x),
 *     trailing operators (3x +), missing exponents (x^), or malformed digits after variables (x2).
 */
public final class AlgebraicExpression {

    private static final Pattern TERM_BODY_PATTERN = Pattern.compile("^(\\d+)?((?:[a-zA-Z](?:\\^[1-9]\\d*)?)*)$");
    private static final Pattern VAR_FACTOR_PATTERN = Pattern.compile("([a-zA-Z])(?:\\^([1-9]\\d*))?");

    /**
     * Canonical variable signature of a monomial term, e.g., {x=1}, {x=2}, {x=1, y=1}, or {} for constants.
     */
    public static final class TermKey implements Comparable<TermKey> {
        public static final TermKey CONSTANT = new TermKey(Collections.emptyMap());

        private final NavigableMap<Character, Integer> exponents;

        public TermKey(Map<Character, Integer> exponents) {
            TreeMap<Character, Integer> normalized = new TreeMap<>();
            if (exponents != null) {
                for (Map.Entry<Character, Integer> entry : exponents.entrySet()) {
                    char v = Character.toLowerCase(entry.getKey());
                    int exp = entry.getValue();
                    if (v < 'a' || v > 'z') {
                        throw new IllegalArgumentException("Unsupported variable character: '" + entry.getKey() + "'");
                    }
                    if (exp <= 0) {
                        throw new IllegalArgumentException("Exponents must be positive integers: " + exp);
                    }
                    normalized.put(v, exp);
                }
            }
            this.exponents = Collections.unmodifiableNavigableMap(normalized);
        }

        public static TermKey singleVariable(char variable, int exponent) {
            return new TermKey(Map.of(variable, exponent));
        }

        public static TermKey unionVariables(Collection<TermKey> keys) {
            TreeMap<Character, Integer> combined = new TreeMap<>();
            for (TermKey key : keys) {
                for (Map.Entry<Character, Integer> e : key.exponents.entrySet()) {
                    combined.merge(e.getKey(), e.getValue(), Math::max);
                }
            }
            return new TermKey(combined);
        }

        public boolean isConstant() {
            return exponents.isEmpty();
        }

        public NavigableMap<Character, Integer> getExponents() {
            return exponents;
        }

        public TermKey scaleExponentsByCount(int count) {
            if (isConstant() || count <= 1) {
                return this;
            }
            TreeMap<Character, Integer> scaled = new TreeMap<>();
            for (Map.Entry<Character, Integer> e : exponents.entrySet()) {
                scaled.put(e.getKey(), e.getValue() * count);
            }
            return new TermKey(scaled);
        }

        public String toVariableString() {
            if (exponents.isEmpty()) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<Character, Integer> e : exponents.entrySet()) {
                sb.append(e.getKey());
                if (e.getValue() > 1) {
                    sb.append('^').append(e.getValue());
                }
            }
            return sb.toString();
        }

        @Override
        public int compareTo(TermKey other) {
            if (this.isConstant() && other.isConstant()) return 0;
            if (this.isConstant()) return 1;  // Constants always sort last
            if (other.isConstant()) return -1;

            Iterator<Map.Entry<Character, Integer>> it1 = this.exponents.entrySet().iterator();
            Iterator<Map.Entry<Character, Integer>> it2 = other.exponents.entrySet().iterator();
            while (it1.hasNext() && it2.hasNext()) {
                Map.Entry<Character, Integer> e1 = it1.next();
                Map.Entry<Character, Integer> e2 = it2.next();
                int varCmp = Character.compare(e1.getKey(), e2.getKey());
                if (varCmp != 0) return varCmp;
                int expCmp = Integer.compare(e2.getValue(), e1.getValue()); // Higher exponent first
                if (expCmp != 0) return expCmp;
            }
            return Integer.compare(this.exponents.size(), other.exponents.size());
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof TermKey that)) return false;
            return exponents.equals(that.exponents);
        }

        @Override
        public int hashCode() {
            return Objects.hash(exponents);
        }

        @Override
        public String toString() {
            return isConstant() ? "CONSTANT" : toVariableString();
        }
    }

    /**
     * Unsimplified parsed term preserving sign and whether the coefficient was explicitly written.
     */
    public record RawTerm(
            int sign,
            BigInteger unsignedCoefficient,
            boolean explicitCoefficient,
            TermKey key
    ) {
        public BigInteger signedCoefficient() {
            return sign < 0 ? unsignedCoefficient.negate() : unsignedCoefficient;
        }
    }

    private final NavigableMap<TermKey, BigInteger> terms;

    private AlgebraicExpression(Map<TermKey, BigInteger> rawMap) {
        TreeMap<TermKey, BigInteger> normalized = new TreeMap<>();
        for (Map.Entry<TermKey, BigInteger> entry : rawMap.entrySet()) {
            if (entry.getValue() != null && !entry.getValue().equals(BigInteger.ZERO)) {
                normalized.merge(entry.getKey(), entry.getValue(), BigInteger::add);
            }
        }
        normalized.values().removeIf(v -> v.equals(BigInteger.ZERO));
        this.terms = Collections.unmodifiableNavigableMap(normalized);
    }

    public static AlgebraicExpression fromTermMap(Map<TermKey, BigInteger> termMap) {
        Objects.requireNonNull(termMap, "termMap must not be null");
        return new AlgebraicExpression(termMap);
    }

    public static AlgebraicExpression parse(String raw) {
        List<RawTerm> rawTerms = parseRawTerms(raw);
        TreeMap<TermKey, BigInteger> map = new TreeMap<>();
        for (RawTerm term : rawTerms) {
            map.merge(term.key(), term.signedCoefficient(), BigInteger::add);
        }
        return new AlgebraicExpression(map);
    }

    public static List<RawTerm> parseRawTerms(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Algebraic expression must not be null or blank.");
        }

        String s = raw.trim();
        // Reject clearly unsupported tokens up front
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (!(Character.isLetterOrDigit(ch) || ch == '+' || ch == '-' || ch == '^' || Character.isWhitespace(ch))) {
                throw new IllegalArgumentException("Unsupported character '" + ch + "' in expression: '" + raw + "'");
            }
        }

        List<RawTerm> result = new ArrayList<>();
        int idx = 0;
        int len = s.length();
        boolean firstTerm = true;

        while (idx < len) {
            while (idx < len && Character.isWhitespace(s.charAt(idx))) {
                idx++;
            }
            if (idx >= len) {
                break;
            }

            int sign = 1;
            char ch = s.charAt(idx);
            if (ch == '+' || ch == '-') {
                sign = (ch == '-') ? -1 : 1;
                idx++;
                while (idx < len && Character.isWhitespace(s.charAt(idx))) {
                    idx++;
                }
                if (idx >= len) {
                    throw new IllegalArgumentException("Trailing operator in expression: '" + raw + "'");
                }
                char next = s.charAt(idx);
                if (next == '+' || next == '-') {
                    throw new IllegalArgumentException("Consecutive operators are not allowed in expression: '" + raw + "'");
                }
            } else if (!firstTerm) {
                throw new IllegalArgumentException("Missing '+' or '-' operator between terms in expression: '" + raw + "'");
            }

            int start = idx;
            while (idx < len && s.charAt(idx) != '+' && s.charAt(idx) != '-' && !Character.isWhitespace(s.charAt(idx))) {
                idx++;
            }

            String token = s.substring(start, idx);
            if (token.isEmpty()) {
                throw new IllegalArgumentException("Empty term in expression: '" + raw + "'");
            }

            // Ensure no stray characters immediately after whitespace before next operator
            while (idx < len && Character.isWhitespace(s.charAt(idx))) {
                idx++;
            }
            if (idx < len && s.charAt(idx) != '+' && s.charAt(idx) != '-') {
                throw new IllegalArgumentException("Missing operator between terms near '" + token + "' in expression: '" + raw + "'");
            }

            result.add(parseSingleTerm(sign, token, raw));
            firstTerm = false;
        }

        if (result.isEmpty()) {
            throw new IllegalArgumentException("No terms found in expression: '" + raw + "'");
        }
        return Collections.unmodifiableList(result);
    }

    private static RawTerm parseSingleTerm(int sign, String token, String fullExpression) {
        Matcher bodyMatcher = TERM_BODY_PATTERN.matcher(token);
        if (!bodyMatcher.matches()) {
            throw new IllegalArgumentException("Malformed term '" + token + "' in expression: '" + fullExpression + "'");
        }

        String coeffPart = bodyMatcher.group(1);
        String varPart = bodyMatcher.group(2);

        if ((coeffPart == null || coeffPart.isEmpty()) && (varPart == null || varPart.isEmpty())) {
            throw new IllegalArgumentException("Malformed term '" + token + "' in expression: '" + fullExpression + "'");
        }

        boolean explicitCoeff = coeffPart != null && !coeffPart.isEmpty();
        BigInteger coeff = explicitCoeff ? new BigInteger(coeffPart) : BigInteger.ONE;

        if (varPart == null || varPart.isEmpty()) {
            return new RawTerm(sign, coeff, true, TermKey.CONSTANT);
        }

        TreeMap<Character, Integer> varExponents = new TreeMap<>();
        Matcher varMatcher = VAR_FACTOR_PATTERN.matcher(varPart);
        int matchedEnd = 0;
        while (varMatcher.find()) {
            if (varMatcher.start() != matchedEnd) {
                throw new IllegalArgumentException("Malformed variable factor in term '" + token + "'");
            }
            char varChar = Character.toLowerCase(varMatcher.group(1).charAt(0));
            int exp = varMatcher.group(2) != null ? Integer.parseInt(varMatcher.group(2)) : 1;
            if (varExponents.containsKey(varChar)) {
                throw new IllegalArgumentException(
                        "Duplicate variable '" + varChar + "' in single term '" + token + "'; use explicit exponent syntax (e.g., x^2).");
            }
            varExponents.put(varChar, exp);
            matchedEnd = varMatcher.end();
        }
        if (matchedEnd != varPart.length()) {
            throw new IllegalArgumentException("Malformed variable portion in term '" + token + "'");
        }

        return new RawTerm(sign, coeff, explicitCoeff, new TermKey(varExponents));
    }

    public NavigableMap<TermKey, BigInteger> getTerms() {
        return terms;
    }

    public boolean isZero() {
        return terms.isEmpty();
    }

    public boolean isEquivalentTo(AlgebraicExpression other) {
        Objects.requireNonNull(other, "other expression must not be null");
        return this.terms.equals(other.terms);
    }

    public String toCanonicalString() {
        if (terms.isEmpty()) {
            return "0";
        }
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<TermKey, BigInteger> entry : terms.entrySet()) {
            TermKey key = entry.getKey();
            BigInteger coeff = entry.getValue();
            boolean negative = coeff.signum() < 0;
            BigInteger absCoeff = coeff.abs();

            if (first) {
                if (negative) {
                    sb.append('-');
                }
            } else {
                sb.append(negative ? " - " : " + ");
            }

            if (key.isConstant()) {
                sb.append(absCoeff);
            } else {
                if (!absCoeff.equals(BigInteger.ONE)) {
                    sb.append(absCoeff);
                }
                sb.append(key.toVariableString());
            }
            first = false;
        }
        return sb.toString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AlgebraicExpression that)) return false;
        return terms.equals(that.terms);
    }

    @Override
    public int hashCode() {
        return Objects.hash(terms);
    }

    @Override
    public String toString() {
        return toCanonicalString();
    }
}
