package com.moa.backend.group.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.moa.backend.group.domain.ReactionType;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.ReactionJpaRepository;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles({"test", "local"})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class LocalFriendPostReactionServiceIntegrationTest {
    @Autowired
    private LocalFriendPostReactionService reactionService;

    @Autowired
    private AppUserJpaRepository userRepository;

    @Autowired
    private FriendGroupJpaRepository groupRepository;

    @Autowired
    private GroupMemberJpaRepository memberRepository;

    @Autowired
    private PostJpaRepository postRepository;

    @Autowired
    private ReactionJpaRepository reactionRepository;

    @Test
    void concurrentSelectionsSaveEachReactionTypeForTheUserAndPost() throws Exception {
        AppUserEntity user = userRepository.save(AppUserEntity.create("reaction-" + UUID.randomUUID(), "테스트 사용자"));
        FriendGroupEntity group = groupRepository.save(FriendGroupEntity.create("친구 그룹", "CONCURRENT"));
        memberRepository.save(GroupMemberEntity.create(group, user));
        PostEntity post = postRepository.save(PostEntity.createFriend(group, user, "공유 글", Instant.now()));
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first = executor.submit(() -> selectAfterSignal(start, user.getId(), group.getId(), post.getId(), "LIKE"));
            Future<?> second = executor.submit(() -> selectAfterSignal(start, user.getId(), group.getId(), post.getId(), "HUG"));
            start.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);

            assertThat(reactionRepository.countByPostId(post.getId())).isEqualTo(2);
            assertThat(reactionRepository.findByPostIdAndUserIdAndType(post.getId(), user.getId(), ReactionType.LIKE)).isPresent();
            assertThat(reactionRepository.findByPostIdAndUserIdAndType(post.getId(), user.getId(), ReactionType.HUG)).isPresent();
        } finally {
            executor.shutdownNow();
        }
    }

    private void selectAfterSignal(CountDownLatch start, Long userId, Long groupId, Long postId, String type) {
        try {
            start.await();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
        reactionService.selectReaction(userId, groupId, postId, type);
    }
}
