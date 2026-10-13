package com.moa.backend.personalfeed.infrastructure.persistence;

import com.moa.backend.group.domain.ReactionType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReactionJpaRepository extends JpaRepository<ReactionEntity, Long> {
    @Query("select reaction from ReactionEntity reaction where reaction.post.id = :postId and reaction.user.id = :userId and reaction.type = :type")
    Optional<ReactionEntity> findByPostIdAndUserIdAndType(@Param("postId") Long postId, @Param("userId") Long userId, @Param("type") ReactionType type);

    @Query("select reaction from ReactionEntity reaction where reaction.post.id in :postIds")
    List<ReactionEntity> findByPostIdIn(@Param("postIds") List<Long> postIds);

    @Query("select reaction from ReactionEntity reaction where reaction.post.id = :postId")
    List<ReactionEntity> findByPostId(@Param("postId") Long postId);

    @Query("select count(reaction) from ReactionEntity reaction where reaction.post.id = :postId")
    long countByPostId(@Param("postId") Long postId);

    @Modifying
    @Query("delete from ReactionEntity reaction where reaction.post.id = :postId")
    void deleteAllByPostId(@Param("postId") Long postId);
}
