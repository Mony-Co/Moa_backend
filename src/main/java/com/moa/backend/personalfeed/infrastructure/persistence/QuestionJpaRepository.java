package com.moa.backend.personalfeed.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;

public interface QuestionJpaRepository extends JpaRepository<QuestionEntity, Long> {
    @EntityGraph(attributePaths = {"user", "recipients", "recipients.user"})
    @Query("select distinct question from QuestionEntity question where question.group.id = :groupId order by question.createdAt desc, question.id desc")
    List<QuestionEntity> findByGroupId(@Param("groupId") Long groupId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select question from QuestionEntity question where question.id = :questionId and question.group.id = :groupId")
    java.util.Optional<QuestionEntity> lockByIdAndGroupId(@Param("questionId") Long questionId, @Param("groupId") Long groupId);
}
