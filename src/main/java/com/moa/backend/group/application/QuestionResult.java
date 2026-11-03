package com.moa.backend.group.application;

import java.time.Instant;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class QuestionResult {
    private final Long id;
    private final Long groupId;
    private final Author asker;
    private final String content;
    private final Instant createdAt;
    private final List<Recipient> recipients;
    private final int answerCount;
    private final List<QuestionAnswerResult> answers;

    @Getter
    @AllArgsConstructor
    public static class Author {
        private final Long id;
        private final String nickname;
        private final String profileImageUrl;
    }

    @Getter
    @AllArgsConstructor
    public static class Recipient {
        private final Long id;
        private final String nickname;
    }
}
