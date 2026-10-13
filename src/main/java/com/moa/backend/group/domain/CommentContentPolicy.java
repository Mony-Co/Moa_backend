package com.moa.backend.group.domain;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;

public final class CommentContentPolicy {
    private CommentContentPolicy() {
    }

    public static String normalize(String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return content.trim();
    }
}
