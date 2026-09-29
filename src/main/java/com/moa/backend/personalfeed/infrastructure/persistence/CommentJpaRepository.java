package com.moa.backend.personalfeed.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommentJpaRepository extends JpaRepository<CommentEntity, CommentId> {
    @Modifying
    @Query("delete from CommentEntity comment where comment.post.id = :postId")
    void deleteAllByPostId(@Param("postId") Long postId);
}
