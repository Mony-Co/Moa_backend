package com.moa.backend.group.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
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
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, creator));

        return new GroupListResult.Group(
                group.getId(),
                group.getName(),
                group.getInviteCode(),
                java.util.List.of(new GroupListResult.Member(
                        creator.getId(),
                        creator.getNickname(),
                        creator.getProfileImageUrl()
                ))
        );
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
