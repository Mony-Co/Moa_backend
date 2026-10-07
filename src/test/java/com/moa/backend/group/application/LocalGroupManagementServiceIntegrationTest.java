package com.moa.backend.group.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles({"test", "local"})
class LocalGroupManagementServiceIntegrationTest {

    @Autowired
    private LocalGroupManagementService localGroupManagementService;

    @Autowired
    private AppUserJpaRepository appUserJpaRepository;

    @Autowired
    private FriendGroupJpaRepository friendGroupJpaRepository;

    @Autowired
    private GroupMemberJpaRepository groupMemberJpaRepository;

    private Long userId;

    @BeforeEach
    void setUp() {
        userId = appUserJpaRepository.save(AppUserEntity.create("test-user", "테스트 사용자")).getId();
    }

    @AfterEach
    void cleanUp() {
        groupMemberJpaRepository.deleteAll();
        friendGroupJpaRepository.deleteAll();
        appUserJpaRepository.deleteAll();
    }

    @Test
    void concurrentJoinRequestsAddTheSameUserOnlyOnce() throws Exception {
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOA77777"));
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executorService = Executors.newFixedThreadPool(2);

        try {
            Future<ErrorCode> first = executorService.submit(joinWhenStarted(ready, start));
            Future<ErrorCode> second = executorService.submit(joinWhenStarted(ready, start));
            ready.await();
            start.countDown();

            List<ErrorCode> results = Arrays.asList(first.get(), second.get());
            assertThat(results).containsExactlyInAnyOrder(null, ErrorCode.GROUP_ALREADY_JOINED);
            assertThat(groupMemberJpaRepository.countByGroupId(group.getId())).isEqualTo(1);
        } finally {
            executorService.shutdownNow();
        }
    }

    @Test
    void leavesOnlyTheCurrentUsersGroupMembership() {
        AppUserEntity currentUser = appUserJpaRepository.findById(userId).orElseThrow();
        AppUserEntity otherUser = appUserJpaRepository.save(AppUserEntity.create("other-user", "다른 사용자"));
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOALEAVE"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, otherUser));

        localGroupManagementService.leaveGroup(userId, group.getId());

        assertThat(groupMemberJpaRepository.existsByGroupIdAndUserId(group.getId(), currentUser.getId())).isFalse();
        assertThat(groupMemberJpaRepository.existsByGroupIdAndUserId(group.getId(), otherUser.getId())).isTrue();
    }

    private Callable<ErrorCode> joinWhenStarted(CountDownLatch ready, CountDownLatch start) {
        return () -> {
            ready.countDown();
            start.await();
            try {
                localGroupManagementService.joinGroupByInviteCode(userId, "MOA77777");
                return null;
            } catch (BusinessException exception) {
                return exception.errorCode();
            }
        };
    }
}
