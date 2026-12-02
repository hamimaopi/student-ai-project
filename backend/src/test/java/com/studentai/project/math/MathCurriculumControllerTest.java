package com.studentai.project.math;

import com.studentai.project.exception.GlobalExceptionHandler;
import com.studentai.project.exception.ResourceNotFoundException;
import com.studentai.project.math.dto.MathMisconceptionResponse;
import com.studentai.project.math.dto.MathTopicResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(MathCurriculumController.class)
@Import(GlobalExceptionHandler.class)
class MathCurriculumControllerTest {

    private static final UUID FRACTIONS_ID = UUID.fromString("00000000-0000-0000-0001-000000000001");
    private static final UUID COMBINING_LIKE_TERMS_ID = UUID.fromString("00000000-0000-0000-0001-000000000002");
    private static final UUID ONE_STEP_EQUATIONS_ID = UUID.fromString("00000000-0000-0000-0001-000000000003");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MathCurriculumService mathCurriculumService;

    @Test
    @DisplayName("GET /api/math/topics returns all 10 ordered Math topics")
    void testGetTopicsEndpoint() throws Exception {
        List<MathTopicResponse> topics = List.of(
                topicDto(FRACTIONS_ID, "FRACTIONS", "Fractions", "Fraction operations", 1),
                topicDto(COMBINING_LIKE_TERMS_ID, "COMBINING_LIKE_TERMS", "Combining Like Terms", "Simplifying expressions", 2),
                topicDto(ONE_STEP_EQUATIONS_ID, "ONE_STEP_EQUATIONS", "One-Step Equations", "Solving one-step equations", 3),
                topicDto(UUID.fromString("00000000-0000-0000-0001-000000000004"), "TWO_STEP_EQUATIONS", "Two-Step Equations", "Solving two-step equations", 4),
                topicDto(UUID.fromString("00000000-0000-0000-0001-000000000005"), "DISTRIBUTIVE_PROPERTY", "Distributive Property", "Distributing across parentheses", 5),
                topicDto(UUID.fromString("00000000-0000-0000-0001-000000000006"), "INTEGERS", "Integers", "Signed number operations", 6),
                topicDto(UUID.fromString("00000000-0000-0000-0001-000000000007"), "RATIOS_PROPORTIONS", "Ratios & Proportions", "Proportional reasoning", 7),
                topicDto(UUID.fromString("00000000-0000-0000-0001-000000000008"), "PERCENTAGES", "Percentages", "Percentage calculations", 8),
                topicDto(UUID.fromString("00000000-0000-0000-0001-000000000009"), "SLOPE_GRAPHING", "Slope & Graphing", "Linear relationships", 9),
                topicDto(UUID.fromString("00000000-0000-0000-0001-000000000010"), "EXPONENTS", "Exponents", "Exponent laws", 10)
        );
        when(mathCurriculumService.getAllTopics()).thenReturn(topics);

        mockMvc.perform(get("/api/math/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(10)))
                .andExpect(jsonPath("$[0].id", is(FRACTIONS_ID.toString())))
                .andExpect(jsonPath("$[0].code", is("FRACTIONS")))
                .andExpect(jsonPath("$[0].title", is("Fractions")))
                .andExpect(jsonPath("$[0].description", is("Fraction operations")))
                .andExpect(jsonPath("$[1].code", is("COMBINING_LIKE_TERMS")))
                .andExpect(jsonPath("$[9].code", is("EXPONENTS")))
                .andExpect(content().string(not(containsStringIgnoringCase("Disease Transmission"))))
                .andExpect(content().string(not(containsStringIgnoringCase("Anthony"))));
    }

    @Test
    @DisplayName("GET /api/math/topics/{topicId}/misconceptions returns Fractions misconceptions with all fields")
    void testGetFractionsMisconceptionsEndpoint() throws Exception {
        List<MathMisconceptionResponse> responses = List.of(
                misconceptionDto(FRACTIONS_ID, "ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY", "Adding Numerators and Denominators Separately", 1),
                misconceptionDto(FRACTIONS_ID, "LARGER_DENOMINATOR_MEANS_LARGER_FRACTION", "Larger Denominator Means Larger Fraction", 2),
                misconceptionDto(FRACTIONS_ID, "FRACTIONS_MUST_ALWAYS_BE_LESS_THAN_ONE_WHOLE", "Fractions Must Always Be Less Than One Whole", 3),
                misconceptionDto(FRACTIONS_ID, "MULTIPLYING_FRACTIONS_ALWAYS_MAKES_THEM_BIGGER", "Multiplying Fractions Always Makes Them Bigger", 4),
                misconceptionDto(FRACTIONS_ID, "DENOMINATORS_DONT_NEED_TO_MATCH_FOR_ADDITION", "Denominators Don’t Need to Match for Addition", 5)
        );
        when(mathCurriculumService.getMisconceptionsByTopicId(FRACTIONS_ID)).thenReturn(responses);

        mockMvc.perform(get("/api/math/topics/{topicId}/misconceptions", FRACTIONS_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].topicId", is(FRACTIONS_ID.toString())))
                .andExpect(jsonPath("$[0].code", is("ADDING_NUMERATORS_AND_DENOMINATORS_SEPARATELY")))
                .andExpect(jsonPath("$[0].title", is("Adding Numerators and Denominators Separately")))
                .andExpect(jsonPath("$[0].description", not(emptyOrNullString())))
                .andExpect(jsonPath("$[0].whyItFeelsRight", not(emptyOrNullString())))
                .andExpect(jsonPath("$[0].targetConcept", not(emptyOrNullString())));
    }

    @Test
    @DisplayName("GET /api/math/topics/{topicId}/misconceptions returns 4 misconceptions for Combining Like Terms")
    void testGetCombiningLikeTermsMisconceptionsEndpoint() throws Exception {
        List<MathMisconceptionResponse> responses = List.of(
                misconceptionDto(COMBINING_LIKE_TERMS_ID, "COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE", "Combining All Terms Regardless of Variable", 1),
                misconceptionDto(COMBINING_LIKE_TERMS_ID, "LONE_VARIABLE_HAS_NO_COEFFICIENT", "Lone Variable Has No Coefficient", 2),
                misconceptionDto(COMBINING_LIKE_TERMS_ID, "SIGN_ERRORS_WHEN_SUBTRACTING_LIKE_TERMS", "Sign Errors When Subtracting Like Terms", 3),
                misconceptionDto(COMBINING_LIKE_TERMS_ID, "ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS", "Adding Exponents When Combining Like Terms", 4)
        );
        when(mathCurriculumService.getMisconceptionsByTopicId(COMBINING_LIKE_TERMS_ID)).thenReturn(responses);

        mockMvc.perform(get("/api/math/topics/{topicId}/misconceptions", COMBINING_LIKE_TERMS_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[0].code", is("COMBINING_ALL_TERMS_REGARDLESS_OF_VARIABLE")))
                .andExpect(jsonPath("$[3].code", is("ADDING_EXPONENTS_WHEN_COMBINING_LIKE_TERMS")));
    }

    @Test
    @DisplayName("GET /api/math/topics/{topicId}/misconceptions returns empty array when topic has no misconceptions")
    void testGetEmptyMisconceptionsEndpoint() throws Exception {
        when(mathCurriculumService.getMisconceptionsByTopicId(ONE_STEP_EQUATIONS_ID)).thenReturn(List.of());

        mockMvc.perform(get("/api/math/topics/{topicId}/misconceptions", ONE_STEP_EQUATIONS_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("GET /api/math/topics/{topicId}/misconceptions returns 404 RESOURCE_NOT_FOUND for invalid topic ID")
    void testGetMisconceptionsUnknownTopicReturns404() throws Exception {
        UUID unknownId = UUID.fromString("99999999-9999-9999-9999-999999999999");
        when(mathCurriculumService.getMisconceptionsByTopicId(unknownId))
                .thenThrow(new ResourceNotFoundException("Math topic not found: " + unknownId));

        mockMvc.perform(get("/api/math/topics/{topicId}/misconceptions", unknownId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.errorCode", is("RESOURCE_NOT_FOUND")))
                .andExpect(jsonPath("$.message", containsString(unknownId.toString())))
                .andExpect(jsonPath("$.path", is("/api/math/topics/" + unknownId + "/misconceptions")));
    }

    private MathTopicResponse topicDto(UUID id, String code, String title, String description, int sortOrder) {
        return MathTopicResponse.builder()
                .id(id)
                .code(code)
                .title(title)
                .description(description)
                .sortOrder(sortOrder)
                .build();
    }

    private MathMisconceptionResponse misconceptionDto(UUID topicId, String code, String title, int sortOrder) {
        return MathMisconceptionResponse.builder()
                .id(UUID.randomUUID())
                .topicId(topicId)
                .code(code)
                .title(title)
                .description("Description for " + title)
                .whyItFeelsRight("Intuition for " + title)
                .targetConcept("Target concept for " + title)
                .sortOrder(sortOrder)
                .build();
    }
}
