package com.studentai.project.math.dto;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MathMisconceptionResponse {
    private UUID id;
    private UUID topicId;
    private String code;
    private String title;
    private String description;
    private String whyItFeelsRight;
    private String targetConcept;
    private Integer sortOrder;
}
