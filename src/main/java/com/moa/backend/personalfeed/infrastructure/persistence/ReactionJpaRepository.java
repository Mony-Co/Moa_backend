package com.moa.backend.personalfeed.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReactionJpaRepository extends JpaRepository<ReactionEntity, Long> {
    @Modifying
    @Query("delete from ReactionEntity reaction where reaction.post.id = :postId")
    void deleteAllByPostId(@Param("postId") Long postId);
}
