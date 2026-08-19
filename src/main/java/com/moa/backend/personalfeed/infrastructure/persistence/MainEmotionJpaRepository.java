package com.moa.backend.personalfeed.infrastructure.persistence;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MainEmotionJpaRepository
        extends JpaRepository<MainEmotionEntity, Long> {

    Optional<MainEmotionEntity> findByUserIdAndDate(Long userId, LocalDate date);

    @Query("""
            select mainEmotion.post.id
              from MainEmotionEntity mainEmotion
             where mainEmotion.user.kakaoId = :kakaoId
               and mainEmotion.date between :startDate and :endDate
            """)
    List<Long> findSelectedPostIdsByUserKakaoIdAndDateBetween(
            @Param("kakaoId") String kakaoId,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate
    );
}
