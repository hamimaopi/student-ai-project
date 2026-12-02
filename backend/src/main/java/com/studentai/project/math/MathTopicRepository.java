package com.studentai.project.math;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface MathTopicRepository extends JpaRepository<MathTopic, UUID> {
    List<MathTopic> findAllByOrderBySortOrderAsc();
}
