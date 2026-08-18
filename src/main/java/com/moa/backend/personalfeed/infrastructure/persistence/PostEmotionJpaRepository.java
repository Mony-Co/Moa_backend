package com.moa.backend.personalfeed.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PostEmotionJpaRepository extends JpaRepository<PostEmotionEntity, Long> {
}
