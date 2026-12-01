package com.studentai.project.ai;

import com.studentai.project.classroom.Scenario;
import com.studentai.project.message.Message;
import com.studentai.project.message.SenderType;
import com.studentai.project.statemachine.StudentState;
import com.studentai.project.student.Student;
import com.studentai.project.student.StudentMentalModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderTest {

    private PromptBuilder promptBuilder;
    private Student student;
    private Scenario scenario;
    private StudentMentalModel mentalModel;

    @BeforeEach
    void setUp() {
        promptBuilder = new PromptBuilder();

        student = Student.builder()
                .id(UUID.randomUUID())
                .name("Sue")
                .gradeLevel("8th grade")
                .personality("Neurodiverse student learning science. Thoughtful and occasionally hesitant. Occasionally uses 'maybe'.")
                .avatarUrl("/images/avatar_sue.jpg")
                .build();

        scenario = Scenario.builder()
                .id(UUID.randomUUID())
                .title("The Cold Virus Spread")
                .description("Sam was sick with a cold. She sat near Anthony in class. Later Anthony got tired playing basketball and got sick.")
                .build();

        mentalModel = StudentMentalModel.builder()
                .id(UUID.randomUUID())
                .student(student)
                .scenario(scenario)
                .wrongBelief("Running hard in basketball directly caused Anthony's cold.")
                .whyItFeelsRight("He felt exhausted immediately during the game and woke up sick the next morning.")
                .defenses(List.of("He was totally fine before the game!", "Exhaustion breaks your body down."))
                .build();
    }

    @Test
    @DisplayName("System prompt includes identity, persona, rules, and misconception")
    void testBuildSystemPromptContainsCoreElements() {
        String prompt = promptBuilder.buildSystemPrompt(
                student,
                scenario,
                mentalModel,
                StudentState.CONFIDENTLY_WRONG,
                0,
                "Initial start."
        );

        assertNotNull(prompt);
        assertTrue(prompt.contains("You are Sue, a 8th grade student"));
        assertTrue(prompt.contains("Neurodiverse student learning science"));
        assertTrue(prompt.contains("The Cold Virus Spread"));
        assertTrue(prompt.contains("Running hard in basketball directly caused Anthony's cold."));
        assertTrue(prompt.contains("He was totally fine before the game!"));
        assertTrue(prompt.contains("CONFIDENTLY_WRONG"));
        assertTrue(prompt.contains("Do NOT start every sentence with 'Um'"));
        assertTrue(prompt.contains("Initial start."));
    }

    @Test
    @DisplayName("DEFENSIVE state instructions change when turnsInState >= 3 (softening)")
    void testDefensiveSoftensAfterThreeTurns() {
        String promptEarly = promptBuilder.buildSystemPrompt(
                student,
                scenario,
                mentalModel,
                StudentState.DEFENSIVE,
                1,
                null
        );

        assertTrue(promptEarly.contains("Push back against what the teacher is saying"));

        String promptSoftened = promptBuilder.buildSystemPrompt(
                student,
                scenario,
                mentalModel,
                StudentState.DEFENSIVE,
                3,
                null
        );

        assertTrue(promptSoftened.contains("Softening"));
        assertTrue(promptSoftened.contains("ask why everyone keeps talking about Sam"));
    }

    @Test
    @DisplayName("Conversation history formats speaker names and labels correctly")
    void testBuildConversationHistory() {
        List<Message> messages = new ArrayList<>();
        messages.add(Message.builder()
                .senderType(SenderType.TEACHER)
                .content("What do you think happened to Anthony?")
                .build());
        messages.add(Message.builder()
                .senderType(SenderType.STUDENT)
                .student(student)
                .content("Basketball made him sick because he ran so hard.")
                .build());

        String history = promptBuilder.buildConversationHistory(messages, "Sue");

        assertTrue(history.contains("Teacher: What do you think happened to Anthony?"));
        assertTrue(history.contains("Sue: Basketball made him sick because he ran so hard."));
    }

    @Test
    @DisplayName("Conversation history truncates to last 8 messages if longer")
    void testBuildConversationHistoryTruncatesWindow() {
        List<Message> messages = new ArrayList<>();
        for (int i = 1; i <= 12; i++) {
            messages.add(Message.builder()
                    .senderType(i % 2 == 1 ? SenderType.TEACHER : SenderType.STUDENT)
                    .content("Turn " + i)
                    .build());
        }

        String history = promptBuilder.buildConversationHistory(messages, "Sue");

        assertFalse(history.contains("Turn 1\n"));
        assertFalse(history.contains("Turn 4\n"));
        assertTrue(history.contains("Turn 5"));
        assertTrue(history.contains("Turn 12"));
    }

    @Test
    @DisplayName("Conversation history handles empty or null list gracefully")
    void testBuildConversationHistoryEmpty() {
        String historyEmpty = promptBuilder.buildConversationHistory(List.of(), "Sue");
        assertEquals("No prior messages. This is the start of the discussion.", historyEmpty);

        String historyNull = promptBuilder.buildConversationHistory(null, "Sue");
        assertEquals("No prior messages. This is the start of the discussion.", historyNull);
    }

    @Test
    @DisplayName("System prompt includes conversational rules for greetings and unrelated questions")
    void testPromptContainsConversationalRules() {
        String prompt = promptBuilder.buildSystemPrompt(
                student,
                scenario,
                mentalModel,
                StudentState.CONFIDENTLY_WRONG,
                0,
                null
        );

        assertTrue(prompt.contains("GREETINGS & CASUAL TALK"));
        assertTrue(prompt.contains("Do NOT force the conversation into the science lesson unless asked."));
        assertTrue(prompt.contains("UNRELATED QUESTIONS"));
        assertTrue(prompt.contains("MIXED QUESTIONS"));
        assertTrue(prompt.contains("PEER INDEPENDENCE"));
        assertTrue(prompt.contains("=== YOUR BELIEFS & MISCONCEPTION (WHEN DISCUSSING THE SCIENCE LESSON) ==="));
        assertTrue(prompt.contains("=== YOUR ACADEMIC MENTAL STATE: [CONFIDENTLY_WRONG] (WHEN DISCUSSING THE LESSON) ==="));
    }

    @Test
    @DisplayName("Multi-student prompt includes classmate personalities and peer focus when referenced")
    void testPromptMultiStudentPeerFocus() {
        Student marcus = Student.builder()
                .id(UUID.randomUUID())
                .name("Marcus")
                .gradeLevel("8th grade")
                .personality("Energetic and enthusiastic")
                .build();

        var participantSue = com.studentai.project.session.SessionParticipant.builder()
                .student(student)
                .build();
        var participantMarcus = com.studentai.project.session.SessionParticipant.builder()
                .student(marcus)
                .build();

        String prompt = promptBuilder.buildSystemPrompt(
                student,
                scenario,
                mentalModel,
                StudentState.CONFIDENTLY_WRONG,
                0,
                null,
                List.of(participantSue, participantMarcus),
                "Marcus"
        );

        assertTrue(prompt.contains("Your classmates sitting next to you are:"));
        assertTrue(prompt.contains("Marcus: Energetic and enthusiastic"));
        assertTrue(prompt.contains("=== PEER DISCUSSION FOCUS ==="));
        assertTrue(prompt.contains("The teacher specifically asked you about what Marcus said."));
    }

    @Test
    @DisplayName("Math classroom prompt enforces under 15 words and single misconception rules")
    void testMathPromptGeneration() {
        Student matty = Student.builder()
                .id(UUID.randomUUID())
                .name("Matty")
                .gradeLevel("8th grade")
                .personality("Confident and articulate.")
                .build();

        Scenario mathScenario = Scenario.builder()
                .id(UUID.randomUUID())
                .title("Combining Like Terms: Simplifying Expressions")
                .description("Simplifying algebraic expressions like 3x + 2y.")
                .build();

        StudentMentalModel mathModel = StudentMentalModel.builder()
                .id(UUID.randomUUID())
                .student(matty)
                .scenario(mathScenario)
                .wrongBelief("Terms with different variables combine into a compound term (3x + 2y = 5xy).")
                .whyItFeelsRight("You have 3 of x and 2 of y, so together you have 5 xy's.")
                .defenses(List.of("3 plus 2 is 5, and x and y are both there!"))
                .build();

        String prompt = promptBuilder.buildSystemPrompt(
                matty,
                mathScenario,
                mathModel,
                StudentState.CONFIDENTLY_WRONG,
                0,
                null
        );

        assertTrue(prompt.contains("UNDER 15 WORDS"));
        assertTrue(prompt.contains("SHARED LESSON MISCONCEPTION"));
        assertTrue(prompt.contains("ACTIVE CLASSROOM LISTENING"));
        assertTrue(prompt.contains("Terms with different variables combine into a compound term"));
        assertTrue(prompt.contains("=== YOUR BELIEFS & MISCONCEPTION (WHEN DISCUSSING THE MATH LESSON) ==="));
        assertTrue(prompt.contains("RULE FOR CONFIDENTLY_WRONG:"));
    }
}
