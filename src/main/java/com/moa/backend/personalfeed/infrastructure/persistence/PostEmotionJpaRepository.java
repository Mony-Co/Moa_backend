package com.moa.backend.personalfeed.infrastructure.persistence;

import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PostEmotionJpaRepository extends JpaRepository<PostEmotionEntity, Long> {
    Optional<PostEmotionEntity> findByPostUserIdAndPostContent(Long userId, String content);

    @Modifying
    @Query("delete from PostEmotionEntity emotion where emotion.post in :posts")
    void deleteAllByPostIn(@Param("posts") Collection<PostEntity> posts);
}
