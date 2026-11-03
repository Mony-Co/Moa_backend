package com.moa.backend.group.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.QuestionEntity;
import org.junit.jupiter.api.Test;

class QuestionAnswerPermissionTest {
    @Test
    void allowsAskerAndSelectedRecipientButNotOtherMembers() {
        AppUserEntity asker = mock(AppUserEntity.class);
        AppUserEntity recipient = mock(AppUserEntity.class);
        when(asker.getId()).thenReturn(1L);
        when(recipient.getId()).thenReturn(2L);
        QuestionEntity question = QuestionEntity.create(null, asker, "질문");
        question.addRecipient(recipient);

        assertThat(question.canBeAnsweredBy(1L)).isTrue();
        assertThat(question.canBeAnsweredBy(2L)).isTrue();
        assertThat(question.canBeAnsweredBy(3L)).isFalse();
    }
}
