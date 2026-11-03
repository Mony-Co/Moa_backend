package com.moa.backend.personalfeed.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuestionAnswerJpaRepository extends JpaRepository<QuestionAnswerEntity, Long> {
    @EntityGraph(attributePaths = "user")
    List<QuestionAnswerEntity> findByQuestionIdInOrderByCreatedAtAscIdAsc(List<Long> questionIds);

    boolean existsByQuestionIdAndUserId(Long questionId, Long userId);
}
