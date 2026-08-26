package com.moa.backend.personalfeed.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostJpaRepository extends JpaRepository<PostEntity, Long> {
    @EntityGraph(attributePaths = {"user", "emotions", "tags"})
    @Query("""
            select distinct p
              from PostEntity p
             where p.user.kakaoId = :kakaoId
               and p.theme = PERSONAL
               and p.createdAt >= :startAt
               and p.createdAt < :endExclusive
             order by p.createdAt desc, p.id desc
            """)
    List<PostEntity> findPersonalFeed(
            @Param("kakaoId") String kakaoId,
            @Param("startAt") Instant startAt,
            @Param("endExclusive") Instant endExclusive
    );

    @EntityGraph(attributePaths = {"user", "emotions"})
    @Query("""
            select p
              from PostEntity p
             where p.id = :postId
               and p.user.kakaoId = :kakaoId
               and p.theme = PERSONAL
            """)
    Optional<PostEntity> findPersonalPostByIdAndUserKakaoId(
            @Param("postId") Long postId,
            @Param("kakaoId") String kakaoId
    );

    @EntityGraph(attributePaths = "tags")
    List<PostEntity> findByUserIdAndContentStartingWith(Long userId, String contentPrefix);
}
