package com.moa.backend.group.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import com.moa.backend.group.domain.QuestionCreationPolicy;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.QuestionAnswerEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.QuestionAnswerJpaRepository;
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
    private final QuestionAnswerJpaRepository questionAnswerJpaRepository;

    public LocalQuestionService(GroupMemberJpaRepository groupMemberJpaRepository, QuestionJpaRepository questionJpaRepository,
                                QuestionAnswerJpaRepository questionAnswerJpaRepository) {
        this.groupMemberJpaRepository = groupMemberJpaRepository;
        this.questionJpaRepository = questionJpaRepository;
        this.questionAnswerJpaRepository = questionAnswerJpaRepository;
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
        return toResult(questionJpaRepository.saveAndFlush(question), List.of());
    }

    @Transactional(readOnly = true)
    public QuestionListResult getQuestions(Long userId, Long groupId) {
        if (!groupMemberJpaRepository.existsByGroupIdAndUserId(groupId, userId)) {
            throw new BusinessException(ErrorCode.GROUP_ACCESS_DENIED);
        }
        List<QuestionEntity> questions = questionJpaRepository.findByGroupId(groupId);
        if (questions.isEmpty()) {
            return new QuestionListResult(List.of());
        }
        Map<Long, List<QuestionAnswerResult>> answersByQuestion = new HashMap<>();
        for (QuestionAnswerEntity answer : questionAnswerJpaRepository.findByQuestionIdInOrderByCreatedAtAscIdAsc(
                questions.stream().map(QuestionEntity::getId).toList())) {
            answersByQuestion.computeIfAbsent(answer.getQuestion().getId(), ignored -> new ArrayList<>())
                    .add(toAnswerResult(answer));
        }
        return new QuestionListResult(questions.stream()
                .map(question -> toResult(question, answersByQuestion.getOrDefault(question.getId(), List.of())))
                .toList());
    }

    @Transactional
    public QuestionAnswerResult createAnswer(Long userId, Long groupId, Long questionId, String content) {
        GroupMemberEntity member = groupMemberJpaRepository.lockMembersForQuestion(groupId, List.of(userId)).stream()
                .findFirst().orElseThrow(() -> new BusinessException(ErrorCode.GROUP_ACCESS_DENIED));
        QuestionEntity question = questionJpaRepository.lockByIdAndGroupId(questionId, groupId)
                .orElseThrow(() -> new BusinessException(ErrorCode.QUESTION_NOT_FOUND));
        if (!question.canBeAnsweredBy(userId)) {
            throw new BusinessException(ErrorCode.QUESTION_ANSWER_DENIED);
        }
        if (questionAnswerJpaRepository.existsByQuestionIdAndUserId(questionId, userId)) {
            throw new BusinessException(ErrorCode.QUESTION_ALREADY_ANSWERED);
        }
        if (content == null || content.isBlank() || content.length() > 500) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }
        return toAnswerResult(questionAnswerJpaRepository.saveAndFlush(
                QuestionAnswerEntity.create(question, member.getUser(), content.trim())));
    }

    private QuestionAnswerResult toAnswerResult(QuestionAnswerEntity answer) {
        return new QuestionAnswerResult(answer.getId(),
                new QuestionResult.Author(answer.getUser().getId(), answer.getUser().getNickname(), answer.getUser().getProfileImageUrl()),
                answer.getContent(), answer.getCreatedAt());
    }

    private QuestionResult toResult(QuestionEntity question, List<QuestionAnswerResult> answers) {
        return new QuestionResult(
                question.getId(),
                question.getGroup().getId(),
                new QuestionResult.Author(question.getUser().getId(), question.getUser().getNickname(), question.getUser().getProfileImageUrl()),
                question.getContent(),
                question.getCreatedAt(),
                question.getRecipients().stream().map(QuestionRecipientEntity::getUser)
                        .map(user -> new QuestionResult.Recipient(user.getId(), user.getNickname()))
                        .toList(),
                answers.size(),
                answers
        );
    }
}
