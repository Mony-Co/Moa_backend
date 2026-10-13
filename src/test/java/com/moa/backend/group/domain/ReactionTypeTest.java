package com.moa.backend.group.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ReactionTypeTest {
    @Test
    void normalizesSupportedReactionCode() {
        assertThat(ReactionType.fromCode(" cheer ")).isEqualTo(ReactionType.CHEER);
    }

    @Test
    void rejectsUnknownReactionCode() {
        assertThatThrownBy(() -> ReactionType.fromCode("UNKNOWN")).isInstanceOf(IllegalArgumentException.class);
    }
}
