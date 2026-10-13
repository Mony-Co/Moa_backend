package com.moa.backend.personalfeed.infrastructure.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "QUESTION_RECIPIENT", uniqueConstraints = @UniqueConstraint(name = "UK_QUESTION_RECIPIENT", columnNames = {"QUESTION_ID", "USER_ID"}))
public class QuestionRecipientEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "QUESTION_ID", nullable = false)
    private QuestionEntity question;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "USER_ID", nullable = false)
    private AppUserEntity user;

    protected QuestionRecipientEntity() {
    }

    private QuestionRecipientEntity(QuestionEntity question, AppUserEntity user) {
        this.question = question;
        this.user = user;
    }

    public static QuestionRecipientEntity create(QuestionEntity question, AppUserEntity user) {
        return new QuestionRecipientEntity(question, user);
    }

    public AppUserEntity getUser() {
        return user;
    }
}
