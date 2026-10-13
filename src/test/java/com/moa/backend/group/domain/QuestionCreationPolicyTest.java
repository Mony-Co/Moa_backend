package com.moa.backend.group.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuestionCreationPolicyTest {
    @Test
    void acceptsOneOrMoreOtherMembersAndMaximumLengthContent() {
        assertThatCode(() -> QuestionCreationPolicy.validate(1L, "질문".repeat(150), List.of(2L, 3L))).doesNotThrowAnyException();
    }

    @Test
    void rejectsEmptyLongOrMissingQuestionAndRecipients() {
        assertInvalidRequest(null, List.of(2L));
        assertInvalidRequest("  ", List.of(2L));
        assertInvalidRequest("질문".repeat(151), List.of(2L));
        assertInvalidRequest("질문", List.of());
    }

    @Test
    void rejectsSelfDuplicateAndTooManyRecipients() {
        assertInvalidRecipient(List.of(1L));
        assertInvalidRecipient(List.of(2L, 2L));
        assertThatThrownBy(() -> QuestionCreationPolicy.validate(1L, "질문", List.of(2L, 3L, 4L, 5L, 6L)))
                .isInstanceOfSatisfying(BusinessException.class, exception -> org.assertj.core.api.Assertions.assertThat(exception.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
    }

    private void assertInvalidRequest(String content, List<Long> recipientIds) {
        assertThatThrownBy(() -> QuestionCreationPolicy.validate(1L, content, recipientIds))
                .isInstanceOfSatisfying(BusinessException.class, exception -> org.assertj.core.api.Assertions.assertThat(exception.errorCode()).isEqualTo(ErrorCode.INVALID_REQUEST));
    }

    private void assertInvalidRecipient(List<Long> recipientIds) {
        assertThatThrownBy(() -> QuestionCreationPolicy.validate(1L, "질문", recipientIds))
                .isInstanceOfSatisfying(BusinessException.class, exception -> org.assertj.core.api.Assertions.assertThat(exception.errorCode()).isEqualTo(ErrorCode.INVALID_QUESTION_RECIPIENT));
    }
}
