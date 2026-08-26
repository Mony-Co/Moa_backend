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

    @BeforeEach
    void setUp() {
        appUserJpaRepository.save(AppUserEntity.create("local-demo-user", "테스트 사용자"));
    }

    @Test
    void savesTheSelectedPostAsTheRepresentativeEmotionForItsRecordDate() {
        LocalDate today = LocalDate.now();
        Long postId = createPersonalPost("대표 감정 테스트 기록");

        var response = localPersonalFeedController.selectRepresentativeEmotion(postId);

        assertThat(response.data().recordDate()).isEqualTo(today);
        assertThat(response.data().postId()).isEqualTo(postId);
        assertThat(localPersonalFeedQueryService.getPersonalFeed(today, today).posts())
                .filteredOn(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::representative)
                .extracting(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::id)
                .containsExactly(postId);

        localPersonalFeedController.clearRepresentativeEmotion(postId);

        assertThat(localPersonalFeedQueryService.getPersonalFeed(today, today).posts())
                .noneMatch(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::representative);
    }

    @Test
    void rejectsSelectingOrClearingAnUnknownPost() {
        assertThatThrownBy(() -> localPersonalFeedController.selectRepresentativeEmotion(Long.MAX_VALUE))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> localPersonalFeedController.clearRepresentativeEmotion(Long.MAX_VALUE))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void updatesAndDeletesAnOwnedPersonalPost() {
        LocalDate today = LocalDate.now();
        Long postId = createPersonalPost("수정 및 삭제 테스트 기록");

        localPersonalFeedController.updatePersonalPost(
                postId,
                new UpdatePersonalPostRequest(
                        "sadness",
                        "수정한 개인 기록",
                        List.of("수정", "테스트"),
                        null
                )
        );
        assertThat(localPersonalFeedQueryService.getPersonalFeed(today, today).posts())
                .filteredOn(post -> post.id().equals(postId))
                .extracting(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::content)
                .containsExactly("수정한 개인 기록");
        assertThat(localPersonalFeedQueryService.getPersonalFeed(today, today).posts())
                .filteredOn(post -> post.id().equals(postId))
                .allSatisfy(post -> {
                    assertThat(post.emotionCode()).isEqualTo("SADNESS");
                    assertThat(post.tags()).containsExactlyInAnyOrder("수정", "테스트");
                });

        localPersonalFeedController.deletePersonalPost(postId);
        assertThat(localPersonalFeedQueryService.getPersonalFeed(today, today).posts())
                .extracting(com.moa.backend.personalfeed.application.PersonalFeedResult.Post::id)
                .doesNotContain(postId);
    }

    @Test
    void createsAnOwnedPersonalPost() {
        Long postId = localPersonalFeedController.createPersonalPost(
                new CreatePersonalPostRequest(
                        "joy",
                        "새로운 개인 기록",
                        List.of("일상", "#기록"),
                        "https://example.com/photo.jpg"
                )
        ).data();

        assertThat(postId).isNotNull();
        entityManager.flush();
        entityManager.clear();
        assertThat(localPersonalFeedQueryService
                .getPersonalFeed(LocalDate.now(), LocalDate.now())
                .posts())
                .filteredOn(post -> post.id().equals(postId))
                .singleElement()
                .satisfies(post -> {
                    assertThat(post.emotionCode()).isEqualTo("JOY");
                    assertThat(post.content()).isEqualTo("새로운 개인 기록");
                    assertThat(post.photoUrl()).isEqualTo("https://example.com/photo.jpg");
                    assertThat(post.tags()).containsExactlyInAnyOrder("일상", "기록");
                });
    }

    private Long createPersonalPost(String content) {
        Long postId = localPersonalFeedController.createPersonalPost(
                new CreatePersonalPostRequest("joy", content, List.of("테스트"), null)
        ).data();
        entityManager.flush();
        entityManager.clear();
        return postId;
    }
}
