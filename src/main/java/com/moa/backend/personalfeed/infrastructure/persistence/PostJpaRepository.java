package com.moa.backend.personalfeed.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostJpaRepository extends JpaRepository<PostEntity, Long> {
    @EntityGraph(attributePaths = {"user", "emotions", "tags"})
    @Query("""
            select distinct p
              from PostEntity p
             where p.user.id = :userId
               and p.theme = PERSONAL
               and p.createdAt >= :startAt
               and p.createdAt < :endExclusive
             order by p.createdAt desc, p.id desc
            """)
    List<PostEntity> findPersonalFeed(
            @Param("userId") Long userId,
            @Param("startAt") Instant startAt,
            @Param("endExclusive") Instant endExclusive
    );

    @EntityGraph(attributePaths = {"user", "emotions", "tags"})
    @Query("""
            select distinct p
              from PostEntity p
             where p.group.id = :groupId
               and p.theme = FRIENDS
             order by p.createdAt desc, p.id desc
            """)
    List<PostEntity> findFriendFeedByGroupId(@Param("groupId") Long groupId);

    @EntityGraph(attributePaths = {"user", "emotions"})
    @Query("""
            select p
              from PostEntity p
             where p.id = :postId
               and p.user.id = :userId
               and p.theme = PERSONAL
            """)
    Optional<PostEntity> findPersonalPostByIdAndUserId(
            @Param("postId") Long postId,
            @Param("userId") Long userId
    );

    @Query("""
            select p
              from PostEntity p
             where p.id = :postId
               and p.group.id = :groupId
               and p.user.id = :userId
               and p.theme = FRIENDS
            """)
    Optional<PostEntity> findFriendPostByIdAndGroupIdAndUserId(
            @Param("postId") Long postId,
            @Param("groupId") Long groupId,
            @Param("userId") Long userId
    );

    @Query("""
            select p
              from PostEntity p
             where p.id = :postId
               and p.group.id = :groupId
               and p.theme = FRIENDS
            """)
    Optional<PostEntity> findFriendPostByIdAndGroupId(
            @Param("postId") Long postId,
            @Param("groupId") Long groupId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PostEntity p where p.id = :postId and p.group.id = :groupId and p.theme = FRIENDS")
    Optional<PostEntity> findFriendPostForReaction(@Param("postId") Long postId, @Param("groupId") Long groupId);

    @Query("""
            select t.content
              from PostEntity p
              join p.tags t
             where p.user.id = :userId
               and p.theme = PERSONAL
             group by t.id, t.content
             order by count(p.id) desc, t.content asc
            """)
    List<String> findFrequentlyUsedPersonalTagContents(
            @Param("userId") Long userId,
            Pageable pageable
    );

    @Query("""
            select t.content
              from PostEntity p
              join p.tags t
             where p.user.id = :userId
               and p.group.id = :groupId
               and p.theme = FRIENDS
             group by t.id, t.content
             order by count(p.id) desc, t.content asc
            """)
    List<String> findFrequentlyUsedFriendTagContents(
            @Param("groupId") Long groupId,
            @Param("userId") Long userId,
            Pageable pageable
    );

}
