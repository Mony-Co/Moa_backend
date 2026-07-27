package com.moa.backend.group.domain;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

class GroupCapacityPolicyTest {

    @Test
    void fourMembersCanJoin() {
        assertThatCode(() -> GroupCapacityPolicy.ensureCanJoin(4))
                .doesNotThrowAnyException();
    }

    @Test
    void fiveMembersCannotJoin() {
        assertThatThrownBy(() -> GroupCapacityPolicy.ensureCanJoin(5))
                .isInstanceOf(BusinessException.class)
                .extracting(exception ->
                        ((BusinessException) exception).errorCode())
                .isEqualTo(ErrorCode.GROUP_FULL);
    }
}
