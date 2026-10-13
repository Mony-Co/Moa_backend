package com.moa.backend.personalfeed.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommentJpaRepository extends JpaRepository<CommentEntity, Long> {
    @EntityGraph(attributePaths = "user")
    @Query("select comment from CommentEntity comment where comment.group.id = :groupId and comment.post.id = :postId order by comment.createdAt asc, comment.id asc")
    List<CommentEntity> findByGroupIdAndPostId(@Param("groupId") Long groupId, @Param("postId") Long postId);

    @EntityGraph(attributePaths = "user")
    @Query("select comment from CommentEntity comment where comment.id = :commentId and comment.group.id = :groupId and comment.post.id = :postId")
    Optional<CommentEntity> findByIdAndGroupIdAndPostId(@Param("commentId") Long commentId, @Param("groupId") Long groupId, @Param("postId") Long postId);

    @Query("select comment.post.id as postId, count(comment.id) as commentCount from CommentEntity comment where comment.post.id in :postIds group by comment.post.id")
    List<PostCommentCount> countByPostIdIn(@Param("postIds") List<Long> postIds);

    @Modifying
    @Query("delete from CommentEntity comment where comment.post.id = :postId")
    void deleteAllByPostId(@Param("postId") Long postId);

    interface PostCommentCount {
        Long getPostId();

        long getCommentCount();
    }
}
