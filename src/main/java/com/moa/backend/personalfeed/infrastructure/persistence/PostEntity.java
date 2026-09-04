package com.moa.backend.personalfeed.infrastructure.persistence;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "POST")
public class PostEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "POST_ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "GROUP_ID")
    private FriendGroupEntity group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "USER_ID", nullable = false)
    private AppUserEntity user;

    @Enumerated(EnumType.STRING)
    @Column(name = "THEME", nullable = false, length = 20)
    private ThemeType theme;

    @Column(name = "CONTENT", columnDefinition = "TEXT")
    private String content;

    @Column(name = "PHOTO_URL", columnDefinition = "TEXT")
    private String photoUrl;

    @Column(name = "CREATED_AT", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "UPDATED_AT", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "post", fetch = FetchType.LAZY)
    private List<PostEmotionEntity> emotions = List.of();

    @ManyToMany(cascade = CascadeType.MERGE)
    @JoinTable(
            name = "POST_TAG",
            joinColumns = @JoinColumn(name = "POST_ID"),
            inverseJoinColumns = @JoinColumn(name = "TAG_ID")
    )
    private Set<TagEntity> tags = new LinkedHashSet<>();

    protected PostEntity() {
    }

    private PostEntity(AppUserEntity user, String content, Instant createdAt) {
        this.user = user;
        this.theme = ThemeType.PERSONAL;
        this.content = content;
        this.createdAt = createdAt;
        this.updatedAt = createdAt;
    }

    public static PostEntity createPersonal(
            AppUserEntity user,
            String content,
            Instant createdAt
    ) {
        return new PostEntity(user, content, createdAt);
    }

    public static PostEntity createFriend(
            FriendGroupEntity group,
            AppUserEntity user,
            String content,
            Instant createdAt
    ) {
        PostEntity post = new PostEntity(user, content, createdAt);
        post.group = group;
        post.theme = ThemeType.FRIENDS;
        return post;
    }

    public void addTag(TagEntity tag) {
        tags.add(tag);
    }

    public void removeAllTags() {
        tags.clear();
    }

    public void updateContent(String content) {
        this.content = content;
    }

    public void updatePhotoUrl(String photoUrl) {
        this.photoUrl = photoUrl;
    }

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = createdAt;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public AppUserEntity getUser() {
        return user;
    }

    public String getContent() {
        return content;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }

    public ThemeType getTheme() {
        return theme;
    }

    public List<PostEmotionEntity> getEmotions() {
        return List.copyOf(emotions);
    }

    public Set<TagEntity> getTags() {
        return Set.copyOf(tags);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
