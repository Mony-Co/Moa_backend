package com.moa.backend.personalfeed.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.personalfeed.infrastructure.LocalDemoPersonalFeedInitializer;
import com.moa.backend.personalfeed.infrastructure.persistence.MainEmotionJpaRepository;
import java.time.LocalDate;
import org.springframework.boot.DefaultApplicationArguments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles({"test", "local"})
class LocalPersonalFeedQueryServiceIntegrationTest {

    @Autowired
    private LocalPersonalFeedQueryService localPersonalFeedQueryService;

    @Autowired
    private LocalDemoPersonalFeedInitializer localDemoPersonalFeedInitializer;

    @Autowired
    private LocalRepresentativeEmotionService localRepresentativeEmotionService;

    @Autowired
    private MainEmotionJpaRepository mainEmotionJpaRepository;

    @Test
    void returnsTwoDemoPersonalPostsForToday() {
        LocalDate today = LocalDate.now();

        PersonalFeedResult result = localPersonalFeedQueryService.getPersonalFeed(
                today,
                today
        );

        assertThat(result.startDate()).isEqualTo(today);
        assertThat(result.endDate()).isEqualTo(today);
        assertThat(result.emptyMessage()).isNull();
        assertThat(result.posts()).hasSize(2);
        assertThat(result.posts())
                .allSatisfy(post -> {
                    assertThat(post.recordDate()).isEqualTo(today);
                    assertThat(post.author().nickname()).isEqualTo("개발용 은정");
                    assertThat(post.tags()).isNotEmpty();
                });
    }

    @Test
    void providesDemoPostsForSeveralDatesWithDifferentEmotions() {
        LocalDate today = LocalDate.now();

        PersonalFeedResult result = localPersonalFeedQueryService.getPersonalFeed(
                today.minusDays(5),
                today
        );

        assertThat(result.posts())
                .extracting(PersonalFeedResult.Post::recordDate)
                .contains(today, today.minusDays(1), today.minusDays(3), today.minusDays(5));
        assertThat(result.posts())
                .extracting(PersonalFeedResult.Post::emotionCode)
                .contains("기쁨", "평온", "불안", "슬픔", "화남");
        assertThat(result.posts())
                .filteredOn(post -> post.recordDate().equals(today.minusDays(3)))
                .extracting(PersonalFeedResult.Post::emotionCode)
                .containsExactlyInAnyOrder("슬픔", "슬픔");
    }

    @Test
    void returnsAnEmptyFeedMessageWhenNoPostsExistForTheRequestedDate() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        PersonalFeedResult result = localPersonalFeedQueryService.getPersonalFeed(
                tomorrow,
                tomorrow
        );

        assertThat(result.posts()).isEmpty();
        assertThat(result.emptyMessage()).isEqualTo("해당 날짜에 작성된 감정 조각이 없어요");
    }

    @Test
    @Transactional
    void replacesTheRepresentativeEmotionForTheSameDate() {
        LocalDate today = LocalDate.now();
        PersonalFeedResult feed = localPersonalFeedQueryService.getPersonalFeed(
                today,
                today
        );
        Long firstPostId = feed.posts().getFirst().id();
        Long secondPostId = feed.posts().get(1).id();

        localRepresentativeEmotionService.selectRepresentativeEmotion(firstPostId);
        localRepresentativeEmotionService.selectRepresentativeEmotion(secondPostId);

        assertThat(mainEmotionJpaRepository.findAll()).hasSize(1);
        assertThat(mainEmotionJpaRepository.findAll().getFirst().getPost().getId())
                .isEqualTo(secondPostId);
        assertThat(localPersonalFeedQueryService.getPersonalFeed(today, today).posts())
                .filteredOn(PersonalFeedResult.Post::representative)
                .extracting(PersonalFeedResult.Post::id)
                .containsExactly(secondPostId);
    }

    @Test
    void rejectsSelectingANonexistentPersonalPost() {
        assertThatThrownBy(() -> localRepresentativeEmotionService
                .selectRepresentativeEmotion(Long.MAX_VALUE))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).errorCode())
                .isEqualTo(com.moa.backend.common.exception.ErrorCode.POST_NOT_FOUND);
    }

    @Test
    void doesNotDuplicateDemoPostsWhenTheApplicationStartsAgain() throws Exception {
        localDemoPersonalFeedInitializer.run(new DefaultApplicationArguments());

        PersonalFeedResult result = localPersonalFeedQueryService.getPersonalFeed(
                LocalDate.now(),
                LocalDate.now()
        );

        assertThat(result.posts()).hasSize(2);
    }

    @Test
    void rejectsAnInvertedDateRange() {
        LocalDate today = LocalDate.now();

        assertThatThrownBy(() -> localPersonalFeedQueryService.getPersonalFeed(
                today,
                today.minusDays(1)
        )).isInstanceOf(BusinessException.class);
    }
}
