package com.moa.backend.personalfeed.application;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@AllArgsConstructor
public class PersonalFeedResult {
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final String emptyMessage;
    private final List<Post> posts;

    @Getter
    @AllArgsConstructor
    public static class Post {
        private final Long id;
        private final Author author;
        private final String emotionCode;
        private final String emotionLabel;
        private final String emotionEmoji;
        private final String content;
        private final String photoUrl;
        private final List<String> tags;
        private final LocalDate recordDate;
        private final Instant createdAt;
        private final boolean representative;

    }

    @Getter
    @AllArgsConstructor
    public static class Author {
        private final Long id;
        private final String nickname;
        private final String profileImageUrl;

    }
}
