package com.studentai.project.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studentai.project.statemachine.StudentState;
import com.studentai.project.statemachine.TeacherStrategy;
import com.studentai.project.statemachine.TransitionRecommendation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class TransitionEvaluator {

    private static final Pattern JSON_BLOCK_PATTERN = Pattern.compile("\\{.*\\}", Pattern.DOTALL);

    private final ChatModel chatModel;
    private final ObjectMapper objectMapper;

    public TeacherMoveEvaluation evaluate(
            String scenarioDescription,
            String wrongBelief,
            StudentState currentState,
            String teacherMessage
    ) {
        String systemInstructions = """
            You are an expert pedagogical evaluator analyzing a teaching interaction.
            A real student (acting as Teacher) is speaking to an AI student who holds a misconception.

            Evaluate the Teacher's latest message and return ONLY a valid JSON object matching this schema:
            {
              "strategy": "TELLING" | "PROBING" | "CONTRADICTION" | "GUIDED_DISCOVERY" | "CONFIRMATION" | "OFF_TOPIC",
              "addressesMisconception": true | false,
              "clarity": "CLEAR_WITH_REASONING" | "PROCEDURAL_ONLY" | "UNCLEAR",
              "recommendation": "ADVANCE" | "STAY" | "REGRESS",
              "turnSummary": "A concise 1-sentence summary of what the teacher did and its likely pedagogical effect."
            }

            Definitions:
            - TELLING: Teacher simply states facts or declares the student is wrong without asking questions or exploring reasons.
            - PROBING: Teacher asks open or diagnostic questions to understand what the student thinks.
            - CONTRADICTION: Teacher highlights a contradiction or counterexample in the student's belief.
            - GUIDED_DISCOVERY: Teacher leads the student step-by-step to discover the mechanism themselves.
            - CONFIRMATION: Teacher affirms the student's correct reasoning.
            - OFF_TOPIC: Unrelated chit-chat, greetings ("Hi", "Good morning"), pleasantries ("How are you?"), personal questions ("fun fact", "weekend"), or statements with NO academic lesson inquiry.

            Rule for Mixed Messages:
            - If the teacher combines a greeting with a lesson question (e.g. "Hi Sue, why did Anthony get sick?" or "Hi Matty, how do we combine 3x + 2y?"), classify by its pedagogical strategy (e.g., PROBING or GUIDED_DISCOVERY), NOT OFF_TOPIC.

            Recommendation Rules:
            - ADVANCE: If the teacher asked a thoughtful question that challenges the misconception or provided clear reasoning that resolves confusion.
            - STAY: If the teacher repeated themselves, gave partial answers, made a weak probe, or engaged in off-topic small talk.
            - REGRESS: If the teacher gave contradictory, confusing, or misleading explanations.

            Do NOT include markdown formatting or explanations outside the JSON object.
            """;

        String userPrompt = String.format("""
            SCENARIO: %s
            STUDENT'S WRONG BELIEF: %s
            STUDENT'S CURRENT STATE: %s
            TEACHER'S LATEST MESSAGE: "%s"
            """,
                scenarioDescription,
                wrongBelief,
                currentState.name(),
                teacherMessage
        );

        try {
            Prompt prompt = new Prompt(List.of(
                    new SystemMessage(systemInstructions),
                    new UserMessage(userPrompt)
            ));

            String rawResponse = chatModel.call(prompt).getResult().getOutput().getText();
            return parseEvaluation(rawResponse, teacherMessage);
        } catch (Exception e) {
            log.warn("Failed to evaluate teacher move via LLM, applying heuristic fallback: {}", e.getMessage());
            return fallbackEvaluation(teacherMessage);
        }
    }

    TeacherMoveEvaluation parseEvaluation(String rawJson, String teacherMessage) {
        if (rawJson == null || rawJson.isBlank()) {
            return fallbackEvaluation(teacherMessage);
        }

        try {
            String extracted = rawJson.trim();
            Matcher matcher = JSON_BLOCK_PATTERN.matcher(extracted);
            if (matcher.find()) {
                extracted = matcher.group(0);
            }

            JsonNode node = objectMapper.readTree(extracted);

            TeacherStrategy strategy = parseStrategy(node.path("strategy").asText());
            boolean addressesMisconception = node.path("addressesMisconception").asBoolean(strategy != TeacherStrategy.OFF_TOPIC);
            String clarity = node.path("clarity").asText("CLEAR_WITH_REASONING");
            TransitionRecommendation recommendation = parseRecommendation(node.path("recommendation").asText());
            String turnSummary = node.path("turnSummary").asText(
                    strategy == TeacherStrategy.OFF_TOPIC ? "Conversational greeting or off-topic exchange." : "Teacher responded to student's reasoning."
            );

            return TeacherMoveEvaluation.builder()
                    .strategy(strategy)
                    .addressesMisconception(addressesMisconception)
                    .clarity(clarity)
                    .recommendation(recommendation)
                    .turnSummary(turnSummary)
                    .build();
        } catch (Exception e) {
            log.warn("Failed to parse evaluator JSON response: '{}', falling back. Error: {}", rawJson, e.getMessage());
            return fallbackEvaluation(teacherMessage);
        }
    }

    private TeacherStrategy parseStrategy(String raw) {
        if (raw == null) return TeacherStrategy.PROBING;
        try {
            return TeacherStrategy.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return TeacherStrategy.PROBING;
        }
    }

    private TransitionRecommendation parseRecommendation(String raw) {
        if (raw == null) return TransitionRecommendation.STAY;
        try {
            return TransitionRecommendation.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return TransitionRecommendation.STAY;
        }
    }

    TeacherMoveEvaluation fallbackEvaluation(String teacherMessage) {
        if (teacherMessage == null || teacherMessage.isBlank()) {
            return TeacherMoveEvaluation.builder()
                    .strategy(TeacherStrategy.OFF_TOPIC)
                    .addressesMisconception(false)
                    .clarity("UNCLEAR")
                    .recommendation(TransitionRecommendation.STAY)
                    .turnSummary("Empty teacher message.")
                    .build();
        }

        String lower = teacherMessage.toLowerCase().trim();
        boolean mentionsScienceLesson = lower.contains("sick") || lower.contains("anthony") || lower.contains("sam")
                || lower.contains("virus") || lower.contains("cold") || lower.contains("germ")
                || lower.contains("basketball") || lower.contains("symptom") || lower.contains("illness")
                || lower.contains("infect") || lower.contains("tired") || lower.contains("exhaust");

        boolean mentionsMathLesson = lower.contains("term") || lower.contains("combine") || lower.contains("like")
                || lower.contains("variable") || lower.contains("exponent") || lower.contains("coefficient")
                || lower.contains("constant") || lower.contains("simplify") || lower.contains("algebra")
                || lower.contains("expression") || lower.contains("equation") || lower.contains("add")
                || lower.contains("plus") || lower.contains("minus") || lower.contains("multiply")
                || lower.contains("substitut") || lower.contains("solve")
                || lower.contains("quiz") || lower.contains("question") || lower.contains("problem")
                || lower.matches(".*\\b[xy]\\b.*") || lower.matches(".*\\b\\d+[a-z]\\b.*");

        boolean mentionsLesson = mentionsScienceLesson || mentionsMathLesson;

        boolean isGreeting = lower.matches("^(hi|hello|hey|good morning|good afternoon|good evening|howdy|what's up|sup|greetings)[!., ]*.*");
        boolean isCasual = isGreeting || lower.contains("weekend") || lower.contains("fun fact")
                || lower.contains("hobby") || lower.contains("hobbies") || lower.contains("lunch")
                || lower.contains("how are you") || lower.contains("how're you") || lower.contains("how was your")
                || lower.contains("favorite");

        if (!mentionsLesson && isCasual) {
            return TeacherMoveEvaluation.builder()
                    .strategy(TeacherStrategy.OFF_TOPIC)
                    .addressesMisconception(false)
                    .clarity("CLEAR_WITH_REASONING")
                    .recommendation(TransitionRecommendation.STAY)
                    .turnSummary("Greeting or casual check-in from teacher.")
                    .build();
        }

        if (!mentionsLesson) {
            return TeacherMoveEvaluation.builder()
                    .strategy(TeacherStrategy.OFF_TOPIC)
                    .addressesMisconception(false)
                    .clarity("CLEAR_WITH_REASONING")
                    .recommendation(TransitionRecommendation.STAY)
                    .turnSummary("Teacher made an off-topic remark.")
                    .build();
        }

        boolean isQuestion = lower.contains("?");
        TeacherStrategy strategy = isQuestion ? TeacherStrategy.PROBING : TeacherStrategy.TELLING;
        TransitionRecommendation rec = isQuestion ? TransitionRecommendation.ADVANCE : TransitionRecommendation.STAY;

        return TeacherMoveEvaluation.builder()
                .strategy(strategy)
                .addressesMisconception(true)
                .clarity("CLEAR_WITH_REASONING")
                .recommendation(rec)
                .turnSummary(isQuestion ? "Teacher asked a question." : "Teacher made a statement.")
                .build();
    }
}
