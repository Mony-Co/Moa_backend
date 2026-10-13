package com.moa.backend.group.application;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CommentResult {
    private final Long id;
    private final Long postId;
    private final Author author;
    private final boolean authorOwned;
    private final String content;
    private final Instant createdAt;
    private final Instant updatedAt;

    @Getter
    @AllArgsConstructor
    public static class Author {
        private final Long id;
        private final String nickname;
        private final String profileImageUrl;
    }
}
