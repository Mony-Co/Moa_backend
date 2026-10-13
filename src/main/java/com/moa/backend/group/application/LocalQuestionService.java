package com.moa.backend.group.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.group.domain.QuestionCreationPolicy;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.QuestionEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.QuestionJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.QuestionRecipientEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalQuestionService {
    private final GroupMemberJpaRepository groupMemberJpaRepository;
    private final QuestionJpaRepository questionJpaRepository;

    public LocalQuestionService(GroupMemberJpaRepository groupMemberJpaRepository, QuestionJpaRepository questionJpaRepository) {
        this.groupMemberJpaRepository = groupMemberJpaRepository;
        this.questionJpaRepository = questionJpaRepository;
    }

    @Transactional
    public QuestionResult createQuestion(Long userId, Long groupId, String content, List<Long> recipientIds) {
        QuestionCreationPolicy.validate(userId, content, recipientIds);

        List<Long> memberIds = new ArrayList<>(recipientIds);
        memberIds.add(userId);
        Map<Long, GroupMemberEntity> membersById = new HashMap<>();
        for (GroupMemberEntity member : groupMemberJpaRepository.lockMembersForQuestion(groupId, memberIds)) {
            membersById.put(member.getUser().getId(), member);
        }
        GroupMemberEntity askerMembership = membersById.get(userId);
        if (askerMembership == null) {
            throw new BusinessException(ErrorCode.GROUP_ACCESS_DENIED);
        }
        if (membersById.size() != memberIds.size()) {
            throw new BusinessException(ErrorCode.INVALID_QUESTION_RECIPIENT);
        }

        QuestionEntity question = QuestionEntity.create(askerMembership.getGroup(), askerMembership.getUser(), content.trim());
        for (Long recipientId : recipientIds) {
            question.addRecipient(membersById.get(recipientId).getUser());
        }
        return toResult(questionJpaRepository.saveAndFlush(question));
    }

    @Transactional(readOnly = true)
    public QuestionListResult getQuestions(Long userId, Long groupId) {
        if (!groupMemberJpaRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new BusinessException(ErrorCode.GROUP_ACCESS_DENIED);
        }
        return new QuestionListResult(questionJpaRepository.findByGroupId(groupId).stream().map(this::toResult).toList());
    }

    private QuestionResult toResult(QuestionEntity question) {
        return new QuestionResult(
                question.getId(),
                question.getGroup().getId(),
                new QuestionResult.Author(question.getUser().getId(), question.getUser().getNickname(), question.getUser().getProfileImageUrl()),
                question.getContent(),
                question.getCreatedAt(),
                question.getRecipients().stream().map(QuestionRecipientEntity::getUser)
                        .map(user -> new QuestionResult.Recipient(user.getId(), user.getNickname()))
                        .toList(),
                0
        );
    }
}
