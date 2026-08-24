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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "POST_EMOTION")
public class PostEmotionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "EMOTION_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "POST_ID", nullable = false)
    private PostEntity post;

    @Column(name = "EMOTION_NAME", nullable = false, length = 20)
    private String emotionName;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;

    protected PostEmotionEntity() {
    }

    private PostEmotionEntity(PostEntity post, String emotionName) {
        this.post = post;
        this.emotionName = emotionName;
    }

    public static PostEmotionEntity create(PostEntity post, String emotionName) {
        return new PostEmotionEntity(post, emotionName);
    }

    public void changeEmotionName(String emotionName) {
        this.emotionName = emotionName;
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

    public String getEmotionName() {
        return emotionName;
    }
}
