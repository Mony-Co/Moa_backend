package com.moa.backend.group.domain;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import java.util.HashSet;
import java.util.List;

public final class QuestionCreationPolicy {
    private QuestionCreationPolicy() {
    }

    public static void validate(Long askerId, String content, List<Long> recipientIds) {
        if (content == null || content.isBlank() || content.length() > 300 || recipientIds == null || recipientIds.isEmpty() || recipientIds.size() > 4) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        if (recipientIds.contains(askerId) || recipientIds.stream().anyMatch(id -> id == null) || new HashSet<>(recipientIds).size() != recipientIds.size()) {
            throw new BusinessException(ErrorCode.INVALID_QUESTION_RECIPIENT);
        }
    }
}
