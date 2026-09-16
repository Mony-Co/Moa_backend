package com.moa.backend.group.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.group.domain.GroupCapacityPolicy;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalGroupManagementService {
    private static final String DEMO_KAKAO_ID = "local-demo-user";
    private static final char[] INVITE_CODE_CHARACTERS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".toCharArray();
    private static final int INVITE_CODE_RANDOM_LENGTH = 5;
    private static final int INVITE_CODE_GENERATION_ATTEMPTS = 10;

    private final AppUserJpaRepository appUserJpaRepository;
    private final FriendGroupJpaRepository friendGroupJpaRepository;
    private final GroupMemberJpaRepository groupMemberJpaRepository;

    public LocalGroupManagementService(AppUserJpaRepository appUserJpaRepository, FriendGroupJpaRepository friendGroupJpaRepository, GroupMemberJpaRepository groupMemberJpaRepository) {
        this.appUserJpaRepository = appUserJpaRepository;
        this.friendGroupJpaRepository = friendGroupJpaRepository;
        this.groupMemberJpaRepository = groupMemberJpaRepository;
    }

    @Transactional
    public GroupListResult.Group createGroup(String name) {
        AppUserEntity creator = appUserJpaRepository.findByKakaoId(DEMO_KAKAO_ID)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create(name.trim(), generateInviteCode()));
        GroupMemberEntity member = groupMemberJpaRepository.save(GroupMemberEntity.create(group, creator));

        return toGroupResult(group, List.of(member));
    }

    @Transactional
    public GroupListResult.Group joinGroupByInviteCode(String inviteCode) {
        FriendGroupEntity group = friendGroupJpaRepository.findByInviteCode(normalizeInviteCode(inviteCode))
                .orElseThrow(() -> new BusinessException(ErrorCode.GROUP_NOT_FOUND));
        AppUserEntity user = appUserJpaRepository.findByKakaoId(DEMO_KAKAO_ID)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));

        if (groupMemberJpaRepository.existsByGroupIdAndUserId(group.getId(), user.getId())) {
            throw new BusinessException(ErrorCode.GROUP_ALREADY_JOINED);
        }

        GroupCapacityPolicy.ensureCanJoin((int) groupMemberJpaRepository.countByGroupId(group.getId()));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, user));

        return toGroupResult(group, groupMemberJpaRepository.findByGroupIdOrderByCreatedAtAsc(group.getId()));
    }

    @Transactional
    public void leaveGroup(Long groupId) {
        GroupMemberEntity groupMember = groupMemberJpaRepository.findByGroupIdAndUserKakaoId(groupId, DEMO_KAKAO_ID)
                .orElseThrow(() -> new BusinessException(ErrorCode.GROUP_ACCESS_DENIED));

        groupMemberJpaRepository.delete(groupMember);
    }

    private GroupListResult.Group toGroupResult(FriendGroupEntity group, List<GroupMemberEntity> members) {
        return new GroupListResult.Group(
                group.getId(),
                group.getName(),
                group.getInviteCode(),
                members.stream()
                        .map(member -> new GroupListResult.Member(
                                member.getUser().getId(),
                                member.getUser().getNickname(),
                                member.getUser().getProfileImageUrl()
                        ))
                        .toList()
        );
    }

    private String normalizeInviteCode(String inviteCode) {
        return inviteCode.trim().toUpperCase(Locale.ROOT);
    }

    private String generateInviteCode() {
        for (int attempt = 0; attempt < INVITE_CODE_GENERATION_ATTEMPTS; attempt++) {
            String inviteCode = newInviteCode();
            if (!friendGroupJpaRepository.existsByInviteCode(inviteCode)) {
                return inviteCode;
            }
        }
        throw new IllegalStateException("고유한 초대 코드를 생성하지 못했습니다.");
    }

    private String newInviteCode() {
        StringBuilder inviteCode = new StringBuilder("MOA");
        for (int index = 0; index < INVITE_CODE_RANDOM_LENGTH; index++) {
            inviteCode.append(INVITE_CODE_CHARACTERS[ThreadLocalRandom.current().nextInt(INVITE_CODE_CHARACTERS.length)]);
        }
        return inviteCode.toString();
    }
}
