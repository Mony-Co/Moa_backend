package com.moa.backend.group.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.personalfeed.infrastructure.persistence.CommentJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.ReactionEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.ReactionJpaRepository;
import java.util.Comparator;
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
    private static final int RECOMMENDED_TAG_LIMIT = 8;

    private final GroupMemberJpaRepository groupMemberJpaRepository;
    private final PostJpaRepository postJpaRepository;
    private final ReactionJpaRepository reactionJpaRepository;
    private final CommentJpaRepository commentJpaRepository;

    public LocalGroupQueryService(
            GroupMemberJpaRepository groupMemberJpaRepository,
            PostJpaRepository postJpaRepository,
            ReactionJpaRepository reactionJpaRepository,
            CommentJpaRepository commentJpaRepository
    ) {
        this.groupMemberJpaRepository = groupMemberJpaRepository;
        this.postJpaRepository = postJpaRepository;
        this.reactionJpaRepository = reactionJpaRepository;
        this.commentJpaRepository = commentJpaRepository;
    }

    @Transactional(readOnly = true)
    public GroupListResult getGroups(Long userId) {
        List<GroupMemberEntity> groupMembers = groupMemberJpaRepository.findGroupsByUserId(userId);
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
    public GroupFeedResult getGroupFeed(Long userId, Long groupId) {
        if (!groupMemberJpaRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new BusinessException(ErrorCode.GROUP_ACCESS_DENIED);
        }

        List<PostEntity> feedPosts = postJpaRepository.findFriendFeedByGroupId(groupId);
        List<Long> postIds = feedPosts.stream().map(PostEntity::getId).toList();
        Map<Long, List<ReactionEntity>> reactionsByPostId = postIds.isEmpty() ? Map.of() : reactionJpaRepository.findByPostIdIn(postIds).stream()
                .collect(Collectors.groupingBy(ReactionEntity::getPostId));
        Map<Long, Long> commentCountsByPostId = postIds.isEmpty() ? Map.of() : commentJpaRepository.countByPostIdIn(postIds).stream()
                .collect(Collectors.toMap(CommentJpaRepository.PostCommentCount::getPostId, CommentJpaRepository.PostCommentCount::getCommentCount));
        List<GroupFeedResult.Post> posts = feedPosts.stream()
                .map(post -> toPost(post, userId, reactionsByPostId.getOrDefault(post.getId(), List.of()), commentCountsByPostId.getOrDefault(post.getId(), 0L)))
                .toList();
        return new GroupFeedResult(groupId, posts);
    }

    @Transactional(readOnly = true)
    public List<String> getRecommendedTags(Long userId, Long groupId) {
        if (!groupMemberJpaRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new BusinessException(ErrorCode.GROUP_ACCESS_DENIED);
        }
        return postJpaRepository.findFrequentlyUsedFriendTagContents(
                groupId,
                userId,
                PageRequest.of(0, RECOMMENDED_TAG_LIMIT)
        );
    }

    private GroupFeedResult.Post toPost(PostEntity post, Long userId, List<ReactionEntity> reactions, long commentCount) {
        return new GroupFeedResult.Post(
                post.getId(),
                new GroupFeedResult.Author(
                        post.getUser().getId(),
                        post.getUser().getNickname(),
                        post.getUser().getProfileImageUrl()
                ),
                userId.equals(post.getUser().getId()),
                post.getEmotions().stream()
                        .map(emotion -> emotion.getEmotionName())
                        .findFirst()
                        .orElse(null),
                post.getContent(),
                post.getPhotoUrl(),
                post.getTags().stream().map(tag -> tag.getContent()).sorted().toList(),
                reactions.size(),
                reactions.stream().map(ReactionEntity::getType).filter(type -> type != null).collect(Collectors.groupingBy(type -> type, Collectors.counting())),
                reactions.stream().filter(reaction -> userId.equals(reaction.getUserId())).map(ReactionEntity::getType).filter(type -> type != null).sorted(Comparator.naturalOrder()).toList(),
                commentCount,
                post.getCreatedAt()
        );
    }
}
