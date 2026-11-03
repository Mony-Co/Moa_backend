package com.moa.backend.group.application;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class QuestionAnswerResult {
    private final Long id;
    private final QuestionResult.Author author;
    private final String content;
    private final Instant createdAt;
}
