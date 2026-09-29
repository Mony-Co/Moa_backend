package com.moa.backend.group.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalGroupQueryService {
    private static final String DEMO_KAKAO_ID = "local-demo-user";
    private static final int RECOMMENDED_TAG_LIMIT = 8;

    private final GroupMemberJpaRepository groupMemberJpaRepository;
    private final PostJpaRepository postJpaRepository;

    public LocalGroupQueryService(GroupMemberJpaRepository groupMemberJpaRepository, PostJpaRepository postJpaRepository) {
        this.groupMemberJpaRepository = groupMemberJpaRepository;
        this.postJpaRepository = postJpaRepository;
    }

    @Transactional(readOnly = true)
    public GroupListResult getGroups() {
        List<GroupMemberEntity> groupMembers = groupMemberJpaRepository.findGroupsByUserKakaoId(DEMO_KAKAO_ID);
        List<Long> groupIds = groupMembers.stream().map(groupMember -> groupMember.getGroup().getId()).toList();
        Map<Long, List<GroupMemberEntity>> membersByGroupId = groupMemberJpaRepository.findByGroupIdIn(groupIds).stream()
                .collect(Collectors.groupingBy(groupMember -> groupMember.getGroup().getId()));

        return new GroupListResult(groupMembers.stream()
                .map(groupMember -> new GroupListResult.Group(
                        groupMember.getGroup().getId(),
                        groupMember.getGroup().getName(),
                        groupMember.getGroup().getInviteCode(),
                        membersByGroupId.getOrDefault(groupMember.getGroup().getId(), List.of()).stream()
                                .map(member -> new GroupListResult.Member(
                                        member.getUser().getId(),
                                        member.getUser().getNickname(),
                                        member.getUser().getProfileImageUrl()
                                ))
                                .toList()
                ))
                .toList());
    }

    @Transactional(readOnly = true)
    public GroupFeedResult getGroupFeed(Long groupId) {
        if (!groupMemberJpaRepository.existsByGroupIdAndUserKakaoId(groupId, DEMO_KAKAO_ID)) {
            throw new BusinessException(ErrorCode.GROUP_ACCESS_DENIED);
        }

        List<GroupFeedResult.Post> posts = postJpaRepository.findFriendFeedByGroupId(groupId).stream()
                .map(this::toPost)
                .toList();
        return new GroupFeedResult(groupId, posts);
    }

    @Transactional(readOnly = true)
    public List<String> getRecommendedTags(Long groupId) {
        if (!groupMemberJpaRepository.existsByGroupIdAndUserKakaoId(groupId, DEMO_KAKAO_ID)) {
            throw new BusinessException(ErrorCode.GROUP_ACCESS_DENIED);
        }
        return postJpaRepository.findFrequentlyUsedFriendTagContents(
                groupId,
                DEMO_KAKAO_ID,
                PageRequest.of(0, RECOMMENDED_TAG_LIMIT)
        );
    }

    private GroupFeedResult.Post toPost(PostEntity post) {
        return new GroupFeedResult.Post(
                post.getId(),
                new GroupFeedResult.Author(
                        post.getUser().getId(),
                        post.getUser().getNickname(),
                        post.getUser().getProfileImageUrl()
                ),
                DEMO_KAKAO_ID.equals(post.getUser().getKakaoId()),
                post.getEmotions().stream()
                        .map(emotion -> emotion.getEmotionName())
                        .findFirst()
                        .orElse(null),
                post.getContent(),
                post.getPhotoUrl(),
                post.getTags().stream().map(tag -> tag.getContent()).sorted().toList(),
                post.getCreatedAt()
        );
    }
}
