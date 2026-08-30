package com.moa.backend.personalfeed.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.MainEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalPersonalFeedQueryService {
    private static final String DEMO_KAKAO_ID = "local-demo-user";
    private static final String EMPTY_PERSONAL_FEED_MESSAGE = "해당 날짜에 작성된 감정 조각이 없어요";
    private static final int RECOMMENDED_TAG_LIMIT = 8;

    private final PostJpaRepository postJpaRepository;
    private final MainEmotionJpaRepository mainEmotionJpaRepository;

    public LocalPersonalFeedQueryService(
            PostJpaRepository postJpaRepository,
            MainEmotionJpaRepository mainEmotionJpaRepository
    ) {
        this.postJpaRepository = postJpaRepository;
        this.mainEmotionJpaRepository = mainEmotionJpaRepository;
    }

    @Transactional(readOnly = true)
    public PersonalFeedResult getPersonalFeed(
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate.isAfter(endDate)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }

        List<PostEntity> personalPosts = postJpaRepository
                .findPersonalFeed(
                        DEMO_KAKAO_ID,
                        startDate.atStartOfDay(ZoneOffset.UTC).toInstant(),
                        endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()
        );
        Set<Long> representativePostIds = new HashSet<>(mainEmotionJpaRepository
                .findSelectedPostIdsByUserKakaoIdAndDateBetween(
                        DEMO_KAKAO_ID,
                        startDate,
                        endDate
                ));
        List<PersonalFeedResult.Post> posts = personalPosts.stream()
                .map(post -> toResult(post, representativePostIds))
                .toList();

        return new PersonalFeedResult(
                startDate,
                endDate,
                posts.isEmpty() ? EMPTY_PERSONAL_FEED_MESSAGE : null,
                posts
        );
    }

    @Transactional(readOnly = true)
    public List<String> getRecommendedTags() {
        return postJpaRepository.findFrequentlyUsedPersonalTagContents(
                DEMO_KAKAO_ID,
                PageRequest.of(0, RECOMMENDED_TAG_LIMIT)
        );
    }

    private PersonalFeedResult.Post toResult(
            PostEntity post,
            Set<Long> representativePostIds
    ) {
        return new PersonalFeedResult.Post(
                post.getId(),
                new PersonalFeedResult.Author(
                        post.getUser().getId(),
                        post.getUser().getNickname(),
                        post.getUser().getProfileImageUrl()
                ),
                post.getEmotions().stream()
                        .map(emotion -> emotion.getEmotionName())
                        .findFirst()
                        .orElse(null),
                post.getEmotions().stream()
                        .map(emotion -> emotion.getEmotionName())
                        .findFirst()
                        .orElse(null),
                null,
                post.getContent(),
                post.getPhotoUrl(),
                post.getTags().stream().map(tag -> tag.getContent()).sorted().toList(),
                post.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate(),
                post.getCreatedAt(),
                representativePostIds.contains(post.getId())
            );
    }
}
