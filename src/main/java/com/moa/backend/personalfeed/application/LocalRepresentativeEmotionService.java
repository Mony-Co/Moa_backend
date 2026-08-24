package com.moa.backend.personalfeed.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.MainEmotionEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.MainEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalRepresentativeEmotionService {
    private static final String DEMO_KAKAO_ID = "local-demo-user";

    private final PostJpaRepository postJpaRepository;
    private final MainEmotionJpaRepository mainEmotionJpaRepository;

    public LocalRepresentativeEmotionService(
            PostJpaRepository postJpaRepository,
            MainEmotionJpaRepository mainEmotionJpaRepository
    ) {
        this.postJpaRepository = postJpaRepository;
        this.mainEmotionJpaRepository = mainEmotionJpaRepository;
    }

    @Transactional
    public RepresentativeEmotionResult selectRepresentativeEmotion(Long postId) {
        PostEntity post = postJpaRepository
                .findPersonalPostByIdAndUserKakaoId(postId, DEMO_KAKAO_ID)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        LocalDate recordDate = post.getCreatedAt()
                .atZone(ZoneOffset.UTC)
                .toLocalDate();

        MainEmotionEntity mainEmotion = mainEmotionJpaRepository
                .findByUserIdAndDate(post.getUser().getId(), recordDate)
                .orElseGet(() -> MainEmotionEntity.create(
                        post.getUser(),
                        post,
                        recordDate
                ));
        mainEmotion.changeSelectedPost(post);
        MainEmotionEntity savedMainEmotion = mainEmotionJpaRepository.save(mainEmotion);

        return new RepresentativeEmotionResult(
                savedMainEmotion.getDate(),
                savedMainEmotion.getPost().getId()
        );
    }

    @Transactional
    public void clearRepresentativeEmotion(Long postId) {
        PostEntity post = postJpaRepository
                .findPersonalPostByIdAndUserKakaoId(postId, DEMO_KAKAO_ID)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        LocalDate recordDate = post.getCreatedAt()
                .atZone(ZoneOffset.UTC)
                .toLocalDate();

        mainEmotionJpaRepository.findByUserIdAndDate(post.getUser().getId(), recordDate)
                .filter(mainEmotion -> mainEmotion.getPost().getId().equals(postId))
                .ifPresent(mainEmotionJpaRepository::delete);
    }
}
