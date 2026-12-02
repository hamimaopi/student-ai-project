package com.studentai.project.math;

import com.studentai.project.math.dto.MathMisconceptionResponse;
import com.studentai.project.math.dto.MathTopicResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/math")
@RequiredArgsConstructor
public class MathCurriculumController {

    private final MathCurriculumService mathCurriculumService;

    @GetMapping("/topics")
    public ResponseEntity<List<MathTopicResponse>> getTopics() {
        return ResponseEntity.ok(mathCurriculumService.getAllTopics());
    }

    @GetMapping("/topics/{topicId}/misconceptions")
    public ResponseEntity<List<MathMisconceptionResponse>> getMisconceptionsByTopic(@PathVariable UUID topicId) {
        return ResponseEntity.ok(mathCurriculumService.getMisconceptionsByTopicId(topicId));
    }
}
