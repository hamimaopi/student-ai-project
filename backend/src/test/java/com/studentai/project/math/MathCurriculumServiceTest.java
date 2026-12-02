package com.studentai.project.math;

import com.studentai.project.exception.ResourceNotFoundException;
import com.studentai.project.math.dto.MathMisconceptionResponse;
import com.studentai.project.math.dto.MathTopicResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MathCurriculumServiceTest {

    private static final UUID FRACTIONS_ID = UUID.fromString("00000000-0000-0000-0001-000000000001");
    private static final UUID COMBINING_LIKE_TERMS_ID = UUID.fromString("00000000-0000-0000-0001-000000000002");
    private static final UUID ONE_STEP_EQUATIONS_ID = UUID.fromString("00000000-0000-0000-0001-000000000003");

    @Mock
    private MathTopicRepository mathTopicRepository;

    @Mock
    private MathMisconceptionRepository mathMisconceptionRepository;

    @InjectMocks
    private MathCurriculumService mathCurriculumService;

    @Test
    @DisplayName("getAllTopics returns all 10 Math topics ordered by sort_order and exposes no Science data")
    void testGetAllTopicsReturnsTenOrderedMathTopics() {
        List<MathTopic> seededTopics = List.of(
                topic(FRACTIONS_ID, "FRACTIONS", "Fractions", "Fraction reasoning", 1),
                topic(COMBINING_LIKE_TERMS_ID, "COMBINING_LIKE_TERMS", "Combining Like Terms", "Like terms", 2),
                topic(ONE_STEP_EQUATIONS_ID, "ONE_STEP_EQUATIONS", "One-Step Equations", "Inverse operations", 3),
                topic(UUID.fromString("00000000-0000-0000-0001-000000000004"), "TWO_STEP_EQUATIONS", "Two-Step Equations", "Two-step solving", 4),
                topic(UUID.fromString("00000000-0000-0000-0001-000000000005"), "DISTRIBUTIVE_PROPERTY", "Distributive Property", "Distributing factors", 5),
                topic(UUID.fromString("00000000-0000-0000-0001-000000000006"), "INTEGERS", "Integers", "Signed operations", 6),
                topic(UUID.fromString("00000000-0000-0000-0001-000000000007"), "RATIOS_PROPORTIONS", "Ratios & Proportions", "Proportional reasoning", 7),
                topic(UUID.fromString("00000000-0000-0000-0001-000000000008"), "PERCENTAGES", "Percentages", "Base and part percentages", 8),
                topic(UUID.fromString("00000000-0000-0000-0001-000000000009"), "SLOPE_GRAPHING", "Slope & Graphing", "Rise over run", 9),
                topic(UUID.fromString("00000000-0000-0000-0001-000000000010"), "EXPONENTS", "Exponents", "Power rules", 10)
        );

        when(mathTopicRepository.findAllByOrderBySortOrderAsc()).thenReturn(seededTopics);

        List<MathTopicResponse> result = mathCurriculumService.getAllTopics();

        assertEquals(10, result.size());
        for (int i = 0; i < result.size(); i++) {
            assertEquals(i + 1, result.get(i).getSortOrder());
            assertNotNull(result.get(i).getId());
            assertNotNull(result.get(i).getCode());
            assertNotNull(result.get(i).getTitle());
            assertNotNull(result.get(i).getDescription());
        }
        assertEquals("FRACTIONS", result.get(0).getCode());
        assertEquals("COMBINING_LIKE_TERMS", result.get(1).getCode());
        assertEquals("EXPONENTS", result.get(9).getCode());

        // Confirm no unrelated Science curriculum items exist in the Math topics response
        assertTrue(result.stream().noneMatch(t ->
                t.getTitle().toLowerCase().contains("science")
                        || t.getTitle().toLowerCase().contains("disease")
                        || t.getTitle().toLowerCase().contains("virus")
                        || t.getDescription().toLowerCase().contains("anthony")));

        verify(mathTopicRepository).findAllByOrderBySortOrderAsc();
        verifyNoInteractions(mathMisconceptionRepository);
    }

    @Test
    @DisplayName("getMisconceptionsByTopicId returns 5 ordered misconceptions for Fractions")
    void testGetMisconceptionsForFractions() {
        MathTopic fractions = topic(FRACTIONS_ID, "FRACTIONS", "Fractions", "Fraction reasoning", 1);
        List<MathMisconception> misconceptions = List.of(
                misconception(fractions, "ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY", "Adding Numerators and Denominators Separately", 1),
                misconception(fractions, "LARGER_DENOMINATOR_MEANS_LARGER_FRACTION", "Larger Denominator Means Larger Fraction", 2),
                misconception(fractions, "FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE", "Fractions Must Always Be Less Than One Whole", 3),
                misconception(fractions, "MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER", "Multiplying Fractions Always Makes Them Bigger", 4),
                misconception(fractions, "DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION", "Denominators Don’t Need to Match for Addition", 5)
        );

        when(mathTopicRepository.existsById(FRACTIONS_ID)).thenReturn(true);
        when(mathMisconceptionRepository.findByTopicIdOrderBySortOrderAsc(FRACTIONS_ID)).thenReturn(misconceptions);

        List<MathMisconceptionResponse> result = mathCurriculumService.getMisconceptionsByTopicId(FRACTIONS_ID);

        assertEquals(5, result.size());
        assertEquals("ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY", result.get(0).getCode());
        assertEquals("DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION", result.get(4).getCode());
        for (int i = 0; i < result.size(); i++) {
            MathMisconceptionResponse item = result.get(i);
            assertEquals(FRACTIONS_ID, item.getTopicId());
            assertEquals(i + 1, item.getSortOrder());
            assertNotNull(item.getId());
            assertNotNull(item.getDescription());
            assertNotNull(item.getWhyItFeelsRight());
            assertNotNull(item.getTargetConcept());
        }
    }

    @Test
    @DisplayName("getMisconceptionsByTopicId returns 4 ordered misconceptions for Combining Like Terms")
    void testGetMisconceptionsForCombiningLikeTerms() {
        MathTopic clt = topic(COMBINING_LIKE_TERMS_ID, "COMBINING_LIKE_TERMS", "Combining Like Terms", "Like terms", 2);
        List<MathMisconception> misconceptions = List.of(
                misconception(clt, "COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE", "Combining All Terms Regardless of Variable", 1),
                misconception(clt, "LONE_VARIABLE_HAS_NO_COEFFICIENT", "Lone Variable Has No Coefficient", 2),
                misconception(clt, "SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS", "Sign Errors When Subtracting Like Terms", 3),
                misconception(clt, "ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS", "Adding Exponents When Combining Like Terms", 4)
        );

        when(mathTopicRepository.existsById(COMBINING_LIKE_TERMS_ID)).thenReturn(true);
        when(mathMisconceptionRepository.findByTopicIdOrderBySortOrderAsc(COMBINING_LIKE_TERMS_ID)).thenReturn(misconceptions);

        List<MathMisconceptionResponse> result = mathCurriculumService.getMisconceptionsByTopicId(COMBINING_LIKE_TERMS_ID);

        assertEquals(4, result.size());
        assertEquals("COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE", result.get(0).getCode());
        assertEquals("ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS", result.get(3).getCode());
        assertTrue(result.stream().allMatch(m -> COMBINING_LIKE_TERMS_ID.equals(m.getTopicId())));
    }

    @Test
    @DisplayName("getMisconceptionsByTopicId returns empty list for a topic with no seeded misconceptions")
    void testGetMisconceptionsForTopicWithNoneSeeded() {
        when(mathTopicRepository.existsById(ONE_STEP_EQUATIONS_ID)).thenReturn(true);
        when(mathMisconceptionRepository.findByTopicIdOrderBySortOrderAsc(ONE_STEP_EQUATIONS_ID)).thenReturn(List.of());

        List<MathMisconceptionResponse> result = mathCurriculumService.getMisconceptionsByTopicId(ONE_STEP_EQUATIONS_ID);

        assertNotNull(result);
        assertTrue(result.isEmpty());
        verify(mathMisconceptionRepository).findByTopicIdOrderBySortOrderAsc(ONE_STEP_EQUATIONS_ID);
    }

    @Test
    @DisplayName("getMisconceptionsByTopicId throws ResourceNotFoundException for unknown topic ID")
    void testGetMisconceptionsForInvalidTopicId() {
        UUID unknownTopicId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(mathTopicRepository.existsById(unknownTopicId)).thenReturn(false);

        ResourceNotFoundException ex = assertThrows(
                ResourceNotFoundException.class,
                () -> mathCurriculumService.getMisconceptionsByTopicId(unknownTopicId)
        );

        assertTrue(ex.getMessage().contains(unknownTopicId.toString()));
        verifyNoInteractions(mathMisconceptionRepository);
    }

    private MathTopic topic(UUID id, String code, String title, String description, int sortOrder) {
        return MathTopic.builder()
                .id(id)
                .code(code)
                .title(title)
                .description(description)
                .sortOrder(sortOrder)
                .build();
    }

    private MathMisconception misconception(MathTopic topic, String code, String title, int sortOrder) {
        return MathMisconception.builder()
                .id(UUID.randomUUID())
                .topic(topic)
                .code(code)
                .title(title)
                .description("Description for " + title)
                .whyItFeelsRight("Intuition for " + title)
                .targetConcept("Target concept for " + title)
                .sortOrder(sortOrder)
                .build();
    }
}
