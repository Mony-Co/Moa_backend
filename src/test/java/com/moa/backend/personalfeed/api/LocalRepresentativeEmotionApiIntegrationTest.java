package com.moa.backend.personalfeed.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.personalfeed.application.LocalPersonalFeedQueryService;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import java.time.LocalDate;
import java.util.List;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles({"test", "local"})
@Transactional
class LocalRepresentativeEmotionApiIntegrationTest {

    @Autowired
    private LocalPersonalFeedController localPersonalFeedController;

    @Autowired
    private LocalPersonalFeedQueryService localPersonalFeedQueryService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private AppUserJpaRepository appUserJpaRepository;

    private Long userId;
    private Jwt jwt;

    @BeforeEach
    void setUp() {
        userId = appUserJpaRepository.save(AppUserEntity.create("test-user", "테스트 사용자")).getId();
        jwt = Jwt.withTokenValue("test").header("alg", "none").subject(userId.toString()).build();
    }

    @Test
    void savesTheSelectedPostAsTheRepresentativeEmotionForItsRecordDate() {
        LocalDate today = LocalDate.now();
        Long postId = createPersonalPost("대표 감정 테스트 기록");

        var response = localPersonalFeedController.selectRepresentativeEmotion(jwt, postId);

        assertThat(response.getData().getRecordDate()).isEqualTo(today);
        assertThat(response.getData().getPostId()).isEqualTo(postId);
        assertThat(localPersonalFeedQueryService.getPersonalFeed(userId, today, today).getPosts())
                .filteredOn(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::isRepresentative)
                .extracting(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::getId)
                .containsExactly(postId);

        localPersonalFeedController.clearRepresentativeEmotion(jwt, postId);

        assertThat(localPersonalFeedQueryService.getPersonalFeed(userId, today, today).getPosts())
                .noneMatch(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::isRepresentative);
    }

    @Test
    void rejectsSelectingOrClearingAnUnknownPost() {
        assertThatThrownBy(() -> localPersonalFeedController.selectRepresentativeEmotion(jwt, Long.MAX_VALUE))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> localPersonalFeedController.clearRepresentativeEmotion(jwt, Long.MAX_VALUE))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updatesAndDeletesAnOwnedPersonalPost() {
        LocalDate today = LocalDate.now();
        Long postId = createPersonalPost("수정 및 삭제 테스트 기록");

        localPersonalFeedController.updatePersonalPost(
                jwt,
                postId,
                new UpdatePersonalPostRequest(
                        "sadness",
                        "수정한 개인 기록",
                        List.of("수정", "테스트"),
                        null
                )
        );
        assertThat(localPersonalFeedQueryService.getPersonalFeed(userId, today, today).getPosts())
                .filteredOn(post -> post.getId().equals(postId))
                .extracting(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::getContent)
                .containsExactly("수정한 개인 기록");
        assertThat(localPersonalFeedQueryService.getPersonalFeed(userId, today, today).getPosts())
                .filteredOn(post -> post.getId().equals(postId))
                .allSatisfy(post -> {
                    assertThat(post.getEmotionCode()).isEqualTo("SADNESS");
                    assertThat(post.getTags()).containsExactlyInAnyOrder("수정", "테스트");
                });

        localPersonalFeedController.deletePersonalPost(jwt, postId);
        assertThat(localPersonalFeedQueryService.getPersonalFeed(userId, today, today).getPosts())
                .extracting(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::getId)
                .doesNotContain(postId);
    }

    @Test
    void createsAnOwnedPersonalPost() {
        Long postId = localPersonalFeedController.createPersonalPost(
                jwt,
                new CreatePersonalPostRequest(
                        "joy",
                        "새로운 개인 기록",
                        List.of("일상", "#기록"),
                        "https://example.com/photo.jpg"
                )
        ).getData();

        assertThat(postId).isNotNull();
        entityManager.flush();
        entityManager.clear();
        assertThat(localPersonalFeedQueryService
                .getPersonalFeed(userId, LocalDate.now(), LocalDate.now())
                .getPosts())
                .filteredOn(post -> post.getId().equals(postId))
                .singleElement()
                .satisfies(post -> {
                    assertThat(post.getEmotionCode()).isEqualTo("JOY");
                    assertThat(post.getContent()).isEqualTo("새로운 개인 기록");
                    assertThat(post.getPhotoUrl()).isEqualTo("https://example.com/photo.jpg");
                    assertThat(post.getTags()).containsExactlyInAnyOrder("일상", "기록");
                });
    }

    @Test
    void returnsUpToEightRecommendedTagsInUsageFrequencyOrder() {
        createPersonalPost("산책 1", List.of("산책", "일상"));
        createPersonalPost("산책 2", List.of("산책", "독서"));
        createPersonalPost("산책 3", List.of("산책", "운동"));
        createPersonalPost("독서 1", List.of("독서", "여행"));
        createPersonalPost("태그 추가", List.of("맛집", "카페", "휴식", "영화", "음악"));
        entityManager.flush();
        entityManager.clear();

        List<String> recommendedTags = localPersonalFeedController.getRecommendedTags(jwt).getData();

        assertThat(recommendedTags).hasSize(8);
        assertThat(recommendedTags).startsWith("산책", "독서");
    }

    private Long createPersonalPost(String content) {
        return createPersonalPost(content, List.of("테스트"));
    }

    private Long createPersonalPost(String content, List<String> tags) {
        Long postId = localPersonalFeedController.createPersonalPost(
                jwt,
                new CreatePersonalPostRequest("joy", content, tags, null)
        ).getData();
        entityManager.flush();
        entityManager.clear();
        return postId;
    }
}
