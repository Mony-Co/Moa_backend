package com.moa.backend.group.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEmotionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.TagEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.TagJpaRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles({"test", "local"})
@Transactional
class LocalGroupQueryServiceIntegrationTest {

    @Autowired
    private LocalGroupQueryService localGroupQueryService;

    @Autowired
    private AppUserJpaRepository appUserJpaRepository;

    @Autowired
    private FriendGroupJpaRepository friendGroupJpaRepository;

    @Autowired
    private GroupMemberJpaRepository groupMemberJpaRepository;

    @Autowired
    private PostJpaRepository postJpaRepository;

    @Autowired
    private PostEmotionJpaRepository postEmotionJpaRepository;

    @Autowired
    private TagJpaRepository tagJpaRepository;

    @Autowired
    private EntityManager entityManager;

    private FriendGroupEntity memberGroup;
    private Long userId;

    @BeforeEach
    void setUp() {
        AppUserEntity demoUser = appUserJpaRepository.save(AppUserEntity.create("test-user", "테스트 사용자"));
        userId = demoUser.getId();
        AppUserEntity friend = appUserJpaRepository.save(AppUserEntity.create("friend-user", "친구"));
        memberGroup = friendGroupJpaRepository.save(FriendGroupEntity.create("모아 메이트", "MOA104"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(memberGroup, demoUser));
        groupMemberJpaRepository.save(GroupMemberEntity.create(memberGroup, friend));

        PostEntity post = postJpaRepository.save(PostEntity.createFriend(
                memberGroup,
                friend,
                "그룹 공유 글",
                Instant.parse("2026-09-04T01:00:00Z")
        ));
        postEmotionJpaRepository.save(PostEmotionEntity.create(post, "JOY"));
        post.addTag(tagJpaRepository.save(TagEntity.create(friend, "산책")));

        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void returnsOnlyGroupsTheCurrentUserBelongsToWithTheirMembers() {
        GroupListResult result = localGroupQueryService.getGroups(userId);

        assertThat(result.getGroups()).singleElement().satisfies(group -> {
            assertThat(group.getId()).isEqualTo(memberGroup.getId());
            assertThat(group.getName()).isEqualTo("모아 메이트");
            assertThat(group.getMembers()).extracting(GroupListResult.Member::getNickname)
                    .containsExactlyInAnyOrder("테스트 사용자", "친구");
        });
    }

    @Test
    void returnsFriendPostsForAGroupTheCurrentUserBelongsTo() {
        GroupFeedResult result = localGroupQueryService.getGroupFeed(userId, memberGroup.getId());

        assertThat(result.getGroupId()).isEqualTo(memberGroup.getId());
        assertThat(result.getPosts()).singleElement().satisfies(post -> {
            assertThat(post.getAuthor().getNickname()).isEqualTo("친구");
            assertThat(post.getEmotionCode()).isEqualTo("JOY");
            assertThat(post.getContent()).isEqualTo("그룹 공유 글");
            assertThat(post.getTags()).containsExactly("산책");
        });
    }

    @Test
    void rejectsReadingAGroupTheCurrentUserDoesNotBelongTo() {
        FriendGroupEntity privateGroup = friendGroupJpaRepository.save(FriendGroupEntity.create("비공개 그룹", "PRIVATE"));

        assertThatThrownBy(() -> localGroupQueryService.getGroupFeed(userId, privateGroup.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting(exception -> ((BusinessException) exception).errorCode())
                .isEqualTo(ErrorCode.GROUP_ACCESS_DENIED);
    }
}
