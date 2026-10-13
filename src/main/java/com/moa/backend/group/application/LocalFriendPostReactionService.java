package com.moa.backend.group.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.group.domain.ReactionType;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalFriendPostReactionService {
    private final AppUserJpaRepository appUserJpaRepository;
    private final GroupMemberJpaRepository groupMemberJpaRepository;
    private final PostJpaRepository postJpaRepository;
    private final ReactionJpaRepository reactionJpaRepository;

    public LocalFriendPostReactionService(
            AppUserJpaRepository appUserJpaRepository,
            GroupMemberJpaRepository groupMemberJpaRepository,
            PostJpaRepository postJpaRepository,
            ReactionJpaRepository reactionJpaRepository
    ) {
        this.appUserJpaRepository = appUserJpaRepository;
        this.groupMemberJpaRepository = groupMemberJpaRepository;
        this.postJpaRepository = postJpaRepository;
        this.reactionJpaRepository = reactionJpaRepository;
    }

    @Transactional
    public FriendPostReactionResult selectReaction(Long userId, Long groupId, Long postId, String reactionCode) {
        if (!groupMemberJpaRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new BusinessException(ErrorCode.GROUP_ACCESS_DENIED);
        }
        ReactionType selectedType;
        try {
            selectedType = ReactionType.fromCode(reactionCode);
        } catch (IllegalArgumentException exception) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }

        PostEntity post = postJpaRepository.findFriendPostForReaction(postId, groupId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        AppUserEntity user = appUserJpaRepository.findById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
        ReactionEntity existing = reactionJpaRepository.findByPostIdAndUserIdAndType(postId, userId, selectedType).orElse(null);
        if (existing == null) {
            reactionJpaRepository.saveAndFlush(ReactionEntity.create(post, user, selectedType));
        } else {
            reactionJpaRepository.delete(existing);
            reactionJpaRepository.flush();
        }

        List<ReactionEntity> reactions = reactionJpaRepository.findByPostId(postId);
        Map<ReactionType, Long> counts = reactions.stream().map(ReactionEntity::getType).filter(type -> type != null)
                .collect(Collectors.groupingBy(type -> type, Collectors.counting()));
        List<ReactionType> myReactionTypes = reactions.stream()
                .filter(reaction -> userId.equals(reaction.getUserId()))
                .map(ReactionEntity::getType)
                .filter(type -> type != null)
                .sorted(Comparator.naturalOrder())
                .toList();
        return new FriendPostReactionResult(postId, myReactionTypes, reactions.size(), counts);
    }
}
