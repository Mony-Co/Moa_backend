package com.moa.backend.group.domain;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;

public final class GroupCapacityPolicy {
    public static final int MAX_MEMBERS = 5;

    private GroupCapacityPolicy() {
    }

    public static void ensureCanJoin(int currentMemberCount) {
        if (currentMemberCount >= MAX_MEMBERS) {
            throw new BusinessException(ErrorCode.GROUP_FULL);
        }
    }
}
