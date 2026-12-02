package com.studentai.project.math;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "math_misconception")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MathMisconception {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private MathTopic topic;

    @Column(nullable = false, unique = true, length = 100)
    private String code;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Column(name = "why_it_feels_right", nullable = false, columnDefinition = "TEXT")
    private String whyItFeelsRight;

    @Column(name = "target_concept", nullable = false, columnDefinition = "TEXT")
    private String targetConcept;

    @Column(name = "sort_order", nullable = false)
    @Builder.Default
    private Integer sortOrder = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
