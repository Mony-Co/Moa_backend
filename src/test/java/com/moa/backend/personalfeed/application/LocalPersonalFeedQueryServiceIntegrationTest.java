package com.moa.backend.personalfeed.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles({"test", "local"})
class LocalPersonalFeedQueryServiceIntegrationTest {

    @Autowired
    private LocalPersonalFeedQueryService localPersonalFeedQueryService;

    @Test
    void returnsOnlyDemoPersonalPostsWithinTheRequestedSevenDayRange() {
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(6);

        PersonalFeedResult result = localPersonalFeedQueryService.getPersonalFeed(
                startDate,
                endDate
        );

        assertThat(result.startDate()).isEqualTo(startDate);
        assertThat(result.endDate()).isEqualTo(endDate);
        assertThat(result.posts()).hasSize(3);
        assertThat(result.posts())
                .allSatisfy(post -> {
                    assertThat(post.recordDate()).isBetween(startDate, endDate);
                    assertThat(post.author().nickname()).isEqualTo("개발용 은정");
                    assertThat(post.tags()).isNotEmpty();
                });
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
