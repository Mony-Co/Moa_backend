package com.moa.backend.group.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

class CommentContentPolicyTest {
    @Test
    void trimsCommentContent() {
        assertThat(CommentContentPolicy.normalize("  오늘도 응원해!  ")).isEqualTo("오늘도 응원해!");
    }

    @Test
    void rejectsNullOrBlankCommentContent() {
        assertThatThrownBy(() -> CommentContentPolicy.normalize(null))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).errorCode())
                .isEqualTo(ErrorCode.INVALID_REQUEST);
        assertThatThrownBy(() -> CommentContentPolicy.normalize("   "))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).errorCode())
                .isEqualTo(ErrorCode.INVALID_REQUEST);
    }
}
