package com.moa.backend.group.application;

import com.moa.backend.group.domain.ReactionType;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class GroupFeedResult {
    private final Long groupId;
    private final List<Post> posts;

    @Getter
    @AllArgsConstructor
    public static class Post {
        private final Long id;
        private final Author author;
        private final boolean authorOwned;
        private final String emotionCode;
        private final String content;
        private final String photoUrl;
        private final List<String> tags;
        private final long reactionCount;
        private final Map<ReactionType, Long> reactionCounts;
        private final List<ReactionType> myReactionTypes;
        private final long commentCount;
        private final Instant createdAt;

    }

    @Getter
    @AllArgsConstructor
    public static class Author {
        private final Long id;
        private final String nickname;
        private final String profileImageUrl;

    }
}
