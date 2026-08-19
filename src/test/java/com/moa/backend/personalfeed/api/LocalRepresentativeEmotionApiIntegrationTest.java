package com.moa.backend.personalfeed.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.moa.backend.personalfeed.application.LocalPersonalFeedQueryService;
import java.time.LocalDate;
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
    }
}
