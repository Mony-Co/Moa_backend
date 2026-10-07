package com.moa.backend.personalfeed.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.MainEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.TagEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.TagJpaRepository;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles({"test", "local"})
@Transactional
class LocalPersonalFeedQueryServiceIntegrationTest {

    @Autowired
    private LocalPersonalFeedQueryService localPersonalFeedQueryService;

    @Autowired
    private LocalRepresentativeEmotionService localRepresentativeEmotionService;

    @Autowired
    private MainEmotionJpaRepository mainEmotionJpaRepository;

    @Autowired
    private AppUserJpaRepository appUserJpaRepository;

    @Autowired
    private PostJpaRepository postJpaRepository;

    @Autowired
    private PostEmotionJpaRepository postEmotionJpaRepository;

    @Autowired
    private TagJpaRepository tagJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private Long userId;

    @BeforeEach
    void setUp() {
        AppUserEntity user = appUserJpaRepository.save(
                AppUserEntity.create("test-user", "테스트 사용자")
        );
        userId = user.getId();
        LocalDate today = LocalDate.now();
        createPost(user, "JOY", "오늘의 첫 기록", today, 9, List.of("산책", "일상"));
        createPost(user, "CALM", "오늘의 두 번째 기록", today, 18, List.of("휴식", "마음"));
        createPost(user, "ANXIETY", "어제의 기록", today.minusDays(1), 10, List.of("마음정리"));
        createPost(user, "JOY", "어제의 저녁 기록", today.minusDays(1), 20, List.of("친구"));
        createPost(user, "SADNESS", "사흘 전 기록", today.minusDays(3), 11, List.of("위로"));
        createPost(user, "SADNESS", "사흘 전 저녁 기록", today.minusDays(3), 19, List.of("휴식"));
        createPost(user, "ANGER", "닷새 전 기록", today.minusDays(5), 15, List.of("감정정리"));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void returnsTwoPersonalPostsForToday() {
        LocalDate today = LocalDate.now();

        PersonalFeedResult result = localPersonalFeedQueryService.getPersonalFeed(userId, today, today);

        assertThat(result.getStartDate()).isEqualTo(today);
        assertThat(result.getEndDate()).isEqualTo(today);
        assertThat(result.getEmptyMessage()).isNull();
        assertThat(result.getPosts()).hasSize(2);
        assertThat(result.getPosts()).allSatisfy(post -> {
            assertThat(post.getRecordDate()).isEqualTo(today);
            assertThat(post.getAuthor().getNickname()).isEqualTo("테스트 사용자");
            assertThat(post.getTags()).isNotEmpty();
        });
    }

    @Test
    void providesPostsForSeveralDatesWithDifferentEmotions() {
        LocalDate today = LocalDate.now();

        PersonalFeedResult result = localPersonalFeedQueryService.getPersonalFeed(userId, today.minusDays(5), today);

        assertThat(result.getPosts())
                .extracting(PersonalFeedResult.Post::getRecordDate)
                .contains(today, today.minusDays(1), today.minusDays(3), today.minusDays(5));
        assertThat(result.getPosts())
                .extracting(PersonalFeedResult.Post::getEmotionCode)
                .contains("JOY", "CALM", "ANXIETY", "SADNESS", "ANGER");
        assertThat(result.getPosts())
                .filteredOn(post -> post.getRecordDate().equals(today.minusDays(3)))
                .extracting(PersonalFeedResult.Post::getEmotionCode)
                .containsExactlyInAnyOrder("SADNESS", "SADNESS");
    }

    @Test
    void returnsAnEmptyFeedMessageWhenNoPostsExistForTheRequestedDate() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        PersonalFeedResult result = localPersonalFeedQueryService.getPersonalFeed(userId, tomorrow, tomorrow);

        assertThat(result.getPosts()).isEmpty();
        assertThat(result.getEmptyMessage()).isEqualTo("해당 날짜에 작성된 감정 조각이 없어요");
    }

    @Test
    void replacesTheRepresentativeEmotionForTheSameDate() {
        LocalDate today = LocalDate.now();
        PersonalFeedResult feed = localPersonalFeedQueryService.getPersonalFeed(userId, today, today);
        Long firstPostId = feed.getPosts().getFirst().getId();
        Long secondPostId = feed.getPosts().get(1).getId();

        localRepresentativeEmotionService.selectRepresentativeEmotion(userId, firstPostId);
        localRepresentativeEmotionService.selectRepresentativeEmotion(userId, secondPostId);

        assertThat(mainEmotionJpaRepository.findAll()).hasSize(1);
        assertThat(mainEmotionJpaRepository.findAll().getFirst().getPost().getId())
                .isEqualTo(secondPostId);
        assertThat(localPersonalFeedQueryService.getPersonalFeed(userId, today, today).getPosts())
                .filteredOn(PersonalFeedResult.Post::isRepresentative)
                .extracting(PersonalFeedResult.Post::getId)
                .containsExactly(secondPostId);
    }

    @Test
    void rejectsSelectingANonexistentPersonalPost() {
        assertThatThrownBy(() -> localRepresentativeEmotionService
                .selectRepresentativeEmotion(userId, Long.MAX_VALUE))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).errorCode())
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
    }

    @Test
    void rejectsAnInvertedDateRange() {
        LocalDate today = LocalDate.now();

        assertThatThrownBy(() -> localPersonalFeedQueryService.getPersonalFeed(userId, today, today.minusDays(1)))
                .isInstanceOf(BusinessException.class);
    }

    private void createPost(
            AppUserEntity user,
            String emotionCode,
            String content,
            LocalDate recordDate,
            int hour,
            List<String> tagContents
    ) {
        PostEntity post = postJpaRepository.save(PostEntity.createPersonal(
                user,
                content,
                recordDate.atTime(hour, 0).toInstant(ZoneOffset.UTC)
        ));
        postEmotionJpaRepository.save(PostEmotionEntity.create(post, emotionCode));
        tagContents.stream()
                .map(tagContent -> tagJpaRepository.save(TagEntity.create(user, tagContent)))
                .forEach(post::addTag);
        postJpaRepository.save(post);
    }
}
