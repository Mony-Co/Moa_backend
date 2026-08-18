package com.moa.backend.personalfeed.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalPersonalFeedQueryService {
    private static final String DEMO_KAKAO_ID = "local-demo-user";

    private final PostJpaRepository postJpaRepository;

    public LocalPersonalFeedQueryService(PostJpaRepository postJpaRepository) {
        this.postJpaRepository = postJpaRepository;
    }

    @Transactional(readOnly = true)
    public PersonalFeedResult getPersonalFeed(
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate.isAfter(endDate)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }

        List<PersonalFeedResult.Post> posts = postJpaRepository
                .findPersonalFeed(
                        DEMO_KAKAO_ID,
                        startDate.atStartOfDay(ZoneOffset.UTC).toInstant(),
                        endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant()
        ).stream().map(this::toResult).toList();

        return new PersonalFeedResult(startDate, endDate, posts);
    }

    private PersonalFeedResult.Post toResult(PostEntity post) {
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
                post.getCreatedAt()
        );
    }
}
