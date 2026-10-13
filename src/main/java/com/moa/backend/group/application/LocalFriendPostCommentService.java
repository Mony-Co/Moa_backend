package com.moa.backend.group.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.group.domain.CommentContentPolicy;
import com.moa.backend.personalfeed.infrastructure.persistence.CommentEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.CommentJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalFriendPostCommentService {
    private final GroupMemberJpaRepository groupMemberJpaRepository;
    private final PostJpaRepository postJpaRepository;
    private final CommentJpaRepository commentJpaRepository;

    public LocalFriendPostCommentService(GroupMemberJpaRepository groupMemberJpaRepository, PostJpaRepository postJpaRepository, CommentJpaRepository commentJpaRepository) {
        this.groupMemberJpaRepository = groupMemberJpaRepository;
        this.postJpaRepository = postJpaRepository;
        this.commentJpaRepository = commentJpaRepository;
    }

    @Transactional
    public CommentResult createComment(Long userId, Long groupId, Long postId, String content) {
        GroupMemberEntity member = findCurrentMembership(userId, groupId);
        PostEntity post = findFriendPost(groupId, postId);
        CommentEntity comment = CommentEntity.create(member.getGroup(), post, member.getUser(), CommentContentPolicy.normalize(content));
        return toResult(commentJpaRepository.saveAndFlush(comment), userId, postId);
    }

    @Transactional(readOnly = true)
    public CommentListResult getComments(Long userId, Long groupId, Long postId) {
        findCurrentMembership(userId, groupId);
        findFriendPost(groupId, postId);
        return new CommentListResult(commentJpaRepository.findByGroupIdAndPostId(groupId, postId).stream()
                .map(comment -> toResult(comment, userId, postId))
                .toList());
    }

    @Transactional
    public CommentResult updateComment(Long userId, Long groupId, Long postId, Long commentId, String content) {
        findCurrentMembership(userId, groupId);
        findFriendPost(groupId, postId);
        CommentEntity comment = findComment(groupId, postId, commentId);
        ensureCommentAuthor(userId, comment);
        comment.changeContent(CommentContentPolicy.normalize(content));
        return toResult(commentJpaRepository.saveAndFlush(comment), userId, postId);
    }

    @Transactional
    public void deleteComment(Long userId, Long groupId, Long postId, Long commentId) {
        findCurrentMembership(userId, groupId);
        findFriendPost(groupId, postId);
        CommentEntity comment = findComment(groupId, postId, commentId);
        ensureCommentAuthor(userId, comment);
        commentJpaRepository.delete(comment);
        commentJpaRepository.flush();
    }

    private GroupMemberEntity findCurrentMembership(Long userId, Long groupId) {
        return groupMemberJpaRepository.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.GROUP_ACCESS_DENIED));
    }

    private PostEntity findFriendPost(Long groupId, Long postId) {
        return postJpaRepository.findFriendPostByIdAndGroupId(postId, groupId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
    }

    private CommentEntity findComment(Long groupId, Long postId, Long commentId) {
        return commentJpaRepository.findByIdAndGroupIdAndPostId(commentId, groupId, postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));
    }

    private void ensureCommentAuthor(Long userId, CommentEntity comment) {
        if (!userId.equals(comment.getUserId())) {
            throw new BusinessException(ErrorCode.COMMENT_ACCESS_DENIED);
        }
    }

    private CommentResult toResult(CommentEntity comment, Long userId, Long postId) {
        return new CommentResult(
                comment.getId(),
                postId,
                new CommentResult.Author(comment.getUser().getId(), comment.getUser().getNickname(), comment.getUser().getProfileImageUrl()),
                userId.equals(comment.getUserId()),
                comment.getContent(),
                comment.getCreatedAt(),
                comment.getUpdatedAt()
        );
    }
}
