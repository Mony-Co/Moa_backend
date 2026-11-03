package com.moa.backend.personalfeed.infrastructure.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "QUESTION_RESPONSE", uniqueConstraints = @UniqueConstraint(name = "UK_QUESTION_RESPONSE_AUTHOR", columnNames = {"QUESTION_ID", "USER_ID"}))
public class QuestionAnswerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "QUESTION_ANSWER_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "QUESTION_ID", nullable = false)
    private QuestionEntity question;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "USER_ID", nullable = false)
    private AppUserEntity user;

    @Column(name = "CONTENT", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;

    protected QuestionAnswerEntity() {
    }

    private QuestionAnswerEntity(QuestionEntity question, AppUserEntity user, String content) {
        this.question = question;
        this.user = user;
        this.content = content;
    }

    public static QuestionAnswerEntity create(QuestionEntity question, AppUserEntity user, String content) {
        return new QuestionAnswerEntity(question, user, content);
    }

    @PrePersist
    void prePersist() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public QuestionEntity getQuestion() { return question; }
    public AppUserEntity getUser() { return user; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
}
