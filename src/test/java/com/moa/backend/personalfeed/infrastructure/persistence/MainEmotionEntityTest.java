package com.moa.backend.personalfeed.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class MainEmotionEntityTest {

    @Test
    void changesTheSelectedPostWithoutChangingItsRecordDate() {
        AppUserEntity user = AppUserEntity.createDemoUser("test-user", "테스트 사용자");
        LocalDate recordDate = LocalDate.of(2026, 8, 19);
        PostEntity firstPost = PostEntity.createPersonal(
                user,
                "첫 번째 기록",
                Instant.parse("2026-08-19T00:00:00Z")
        );
        PostEntity replacementPost = PostEntity.createPersonal(
                user,
                "두 번째 기록",
                Instant.parse("2026-08-19T12:00:00Z")
        );
        MainEmotionEntity mainEmotion = MainEmotionEntity.create(
                user,
                firstPost,
                recordDate
        );

        mainEmotion.changeSelectedPost(replacementPost);

        assertThat(mainEmotion.getPost()).isSameAs(replacementPost);
        assertThat(mainEmotion.getDate()).isEqualTo(recordDate);
    }
}
