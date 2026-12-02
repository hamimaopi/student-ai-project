package com.studentai.project.math;

import com.studentai.project.exception.ResourceNotFoundException;
import com.studentai.project.math.dto.MathMisconceptionResponse;
import com.studentai.project.math.dto.MathTopicResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MathCurriculumService {

    private final MathTopicRepository mathTopicRepository;
    private final MathMisconceptionRepository mathMisconceptionRepository;

    public List<MathTopicResponse> getAllTopics() {
        return mathTopicRepository.findAllByOrderBySortOrderAsc().stream()
                .map(this::toTopicResponse)
                .toList();
    }

    public List<MathMisconceptionResponse> getMisconceptionsByTopicId(UUID topicId) {
        if (!mathTopicRepository.existsById(topicId)) {
            throw new ResourceNotFoundException("Math topic not found: " + topicId);
        }

        return mathMisconceptionRepository.findByTopicIdOrderBySortOrderAsc(topicId).stream()
                .map(misconception -> toMisconceptionResponse(misconception, topicId))
                .toList();
    }

    private MathTopicResponse toTopicResponse(MathTopic topic) {
        return MathTopicResponse.builder()
                .id(topic.getId())
                .code(topic.getCode())
                .title(topic.getTitle())
                .description(topic.getDescription())
                .sortOrder(topic.getSortOrder())
                .build();
    }

    private MathMisconceptionResponse toMisconceptionResponse(MathMisconception misconception, UUID fallbackTopicId) {
        UUID resolvedTopicId = misconception.getTopic() != null
                ? misconception.getTopic().getId()
                : fallbackTopicId;

        return MathMisconceptionResponse.builder()
                .id(misconception.getId())
                .topicId(resolvedTopicId)
                .code(misconception.getCode())
                .title(misconception.getTitle())
                .description(misconception.getDescription())
                .whyItFeelsRight(misconception.getWhyItFeelsRight())
                .targetConcept(misconception.getTargetConcept())
                .sortOrder(misconception.getSortOrder())
                .build();
    }
}
