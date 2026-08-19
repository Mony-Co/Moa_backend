package com.moa.backend.personalfeed.application;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record PersonalFeedResult(
        LocalDate startDate,
        LocalDate endDate,
        String emptyMessage,
        List<Post> posts
) {

    public record Post(
            Long id,
            Author author,
            String emotionCode,
            String emotionLabel,
            String emotionEmoji,
            String content,
            String photoUrl,
            List<String> tags,
            LocalDate recordDate,
            Instant createdAt,
            boolean representative
        ) {
    }

    public record Author(Long id, String nickname, String profileImageUrl) {
    }
}
