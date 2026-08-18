package com.moa.backend.personalfeed.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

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
    List<PostEntity> findPersonalFeed(String kakaoId, Instant startAt, Instant endExclusive);

    @EntityGraph(attributePaths = "tags")
    List<PostEntity> findByUserIdAndContentStartingWith(Long userId, String contentPrefix);
}
