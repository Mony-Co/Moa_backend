package com.moa.backend.personalfeed.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.personalfeed.application.LocalPersonalFeedQueryService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles({"test", "local"})
class LocalRepresentativeEmotionApiIntegrationTest {

    @Autowired
    private LocalPersonalFeedController localPersonalFeedController;

    @Autowired
    private LocalPersonalFeedQueryService localPersonalFeedQueryService;

    @Test
    @Transactional
    void savesTheSelectedPostAsTheRepresentativeEmotionForItsRecordDate() {
        LocalDate today = LocalDate.now();
        Long postId = localPersonalFeedQueryService.getPersonalFeed(today, today)
                .posts()
                .getFirst()
                .id();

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
    @Transactional
    void updatesAndDeletesAnOwnedPersonalPost() {
        LocalDate today = LocalDate.now();
        Long postId = localPersonalFeedQueryService.getPersonalFeed(today, today)
                .posts()
                .getFirst()
                .id();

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
}
