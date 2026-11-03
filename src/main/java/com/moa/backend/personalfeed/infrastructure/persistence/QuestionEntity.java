package com.moa.backend.personalfeed.infrastructure.persistence;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "QUESTION")
public class QuestionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "QUESTION_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "GROUP_ID", nullable = false)
    private FriendGroupEntity group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "USER_ID", nullable = false)
    private AppUserEntity user;

    @Column(name = "CONTENT", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "question", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<QuestionRecipientEntity> recipients = new ArrayList<>();

    protected QuestionEntity() {
    }

    private QuestionEntity(FriendGroupEntity group, AppUserEntity user, String content) {
        this.group = group;
        this.user = user;
        this.content = content;
    }

    public static QuestionEntity create(FriendGroupEntity group, AppUserEntity user, String content) {
        return new QuestionEntity(group, user, content);
    }

    public void addRecipient(AppUserEntity recipient) {
        if (user.getId().equals(recipient.getId()) || recipients.stream().anyMatch(item -> item.getUser().getId().equals(recipient.getId()))) {
            throw new BusinessException(ErrorCode.INVALID_QUESTION_RECIPIENT);
        }
        recipients.add(QuestionRecipientEntity.create(this, recipient));
    }

    public boolean canBeAnsweredBy(Long userId) {
        return user.getId().equals(userId)
                || recipients.stream().anyMatch(recipient -> recipient.getUser().getId().equals(userId));
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public FriendGroupEntity getGroup() {
        return group;
    }

    public AppUserEntity getUser() {
        return user;
    }

    public String getContent() {
        return content;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<QuestionRecipientEntity> getRecipients() {
        return List.copyOf(recipients);
    }
}
