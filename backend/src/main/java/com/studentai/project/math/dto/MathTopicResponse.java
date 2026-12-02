package com.studentai.project.math.dto;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MathTopicResponse {
    private UUID id;
    private String code;
    private String title;
    private String description;
    private Integer sortOrder;
}
