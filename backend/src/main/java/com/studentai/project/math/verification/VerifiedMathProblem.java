package com.studentai.project.math.verification;

import lombok.Builder;
import lombok.Value;

import java.util.List;
import java.util.Map;

/**
 * Immutable result produced and guaranteed by MathProblemVerifier.
 * All mathematical answers in this record are computed deterministically in Java.
 */
@Value
@Builder
public class VerifiedMathProblem {
    String topicCode;
    String misconceptionCode;
    String problemExpression;
    String problemPrompt;
    String verifiedCorrectAnswer;
    String primaryMisconceptionAnswer;
    List<String> validMisconceptionAnswers;
    Map<String, String> studentMisconceptionAnswers;
}
