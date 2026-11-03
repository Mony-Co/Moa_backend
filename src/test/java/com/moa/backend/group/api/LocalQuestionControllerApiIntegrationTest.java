package com.moa.backend.group.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.QuestionJpaRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "local"})
@Transactional
class LocalQuestionControllerApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserJpaRepository appUserJpaRepository;

    @Autowired
    private FriendGroupJpaRepository friendGroupJpaRepository;

    @Autowired
    private GroupMemberJpaRepository groupMemberJpaRepository;

    @Autowired
    private QuestionJpaRepository questionJpaRepository;

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc unauthenticatedMockMvc;
    private AppUserEntity asker;
    private AppUserEntity recipient;
    private AppUserEntity outsider;
    private AppUserEntity otherMember;
    private FriendGroupEntity group;

    private Long createQuestion() throws Exception {
        String body = "{\"content\":\"오늘 어땠어?\",\"recipientIds\":[" + recipient.getId() + "]}";
        mockMvc.perform(post("/api/v1/groups/{groupId}/questions", group.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        return questionJpaRepository.findByGroupId(group.getId()).get(0).getId();
    }

    @BeforeEach
    void setUp() {
        asker = appUserJpaRepository.save(AppUserEntity.create("question-asker", "질문 작성자"));
        recipient = appUserJpaRepository.save(AppUserEntity.create("question-recipient", "받는 친구"));
        outsider = appUserJpaRepository.save(AppUserEntity.create("question-outsider", "그룹 밖 사용자"));
        otherMember = appUserJpaRepository.save(AppUserEntity.create("question-other-member", "다른 멤버"));
        group = friendGroupJpaRepository.save(FriendGroupEntity.create("질문 그룹", "QUESTION1"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, asker));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, recipient));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, otherMember));
        unauthenticatedMockMvc = mockMvc;
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .defaultRequest(get("/").with(jwt().jwt(builder -> builder.subject(asker.getId().toString()))))
                .build();
    }

    @Test
    void createsQuestionForCurrentMemberAndShowsItToEntireGroup() throws Exception {
        String body = "{\"content\":\"  오늘 기분이 어때?  \",\"recipientIds\":[" + recipient.getId() + "]}";

        mockMvc.perform(post("/api/v1/groups/{groupId}/questions", group.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.content").value("오늘 기분이 어때?"))
                .andExpect(jsonPath("$.data.asker.id").value(asker.getId()))
                .andExpect(jsonPath("$.data.recipients[0].id").value(recipient.getId()))
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/groups/{groupId}/questions", group.getId())
                        .with(jwt().jwt(builder -> builder.subject(recipient.getId().toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questions[0].content").value("오늘 기분이 어때?"))
                .andExpect(jsonPath("$.data.questions[0].recipients[0].nickname").value("받는 친구"));
        assertThat(questionJpaRepository.count()).isEqualTo(1);
    }

    @Test
    void rejectsInvalidRecipientsWithoutSavingQuestion() throws Exception {
        String path = "/api/v1/groups/{groupId}/questions";
        List<String> bodies = List.of(
                "{\"content\":\"질문\",\"recipientIds\":[]}",
                "{\"content\":\"질문\",\"recipientIds\":[" + asker.getId() + "]}",
                "{\"content\":\"질문\",\"recipientIds\":[" + recipient.getId() + "," + recipient.getId() + "]}",
                "{\"content\":\"질문\",\"recipientIds\":[" + outsider.getId() + "]}",
                "{\"content\":\"   \",\"recipientIds\":[" + recipient.getId() + "]}"
        );
        for (String body : bodies) {
            mockMvc.perform(post(path, group.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest());
        }
        assertThat(questionJpaRepository.count()).isZero();
    }

    @Test
    void rejectsUnauthenticatedAndFormerMembersForCreateAndRead() throws Exception {
        String path = "/api/v1/groups/{groupId}/questions";
        String body = "{\"content\":\"질문\",\"recipientIds\":[" + recipient.getId() + "]}";
        unauthenticatedMockMvc.perform(post(path, group.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        unauthenticatedMockMvc.perform(get(path, group.getId())).andExpect(status().isUnauthorized());

        groupMemberJpaRepository.delete(groupMemberJpaRepository.findByGroupIdAndUserId(group.getId(), asker.getId()).orElseThrow());
        groupMemberJpaRepository.flush();
        mockMvc.perform(post(path, group.getId()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(path, group.getId())).andExpect(status().isForbidden());
    }

    @Test
    void recipientCanAnswerOnceAndGroupSeesAnswer() throws Exception {
        Long questionId = createQuestion();
        String path = "/api/v1/groups/{groupId}/questions/{questionId}/answers";
        String answer = "{\"content\":\"  좋아요.  \"}";

        mockMvc.perform(post(path, group.getId(), questionId)
                        .with(jwt().jwt(builder -> builder.subject(recipient.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.content").value("좋아요."))
                .andExpect(jsonPath("$.data.author.id").value(recipient.getId()));
        mockMvc.perform(post(path, group.getId(), questionId)
                        .with(jwt().jwt(builder -> builder.subject(recipient.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/groups/{groupId}/questions", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questions[0].answerCount").value(1))
                .andExpect(jsonPath("$.data.questions[0].answers[0].content").value("좋아요."));
    }

    @Test
    void askerCanAnswerOnceWithoutBeingListedAsRecipient() throws Exception {
        Long questionId = createQuestion();
        String path = "/api/v1/groups/{groupId}/questions/{questionId}/answers";
        String answer = "{\"content\":\"질문자인 나의 답변\"}";

        mockMvc.perform(post(path, group.getId(), questionId)
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.author.id").value(asker.getId()));
        mockMvc.perform(post(path, group.getId(), questionId)
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isConflict());
        mockMvc.perform(get("/api/v1/groups/{groupId}/questions", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.questions[0].recipients.length()").value(1))
                .andExpect(jsonPath("$.data.questions[0].recipients[0].id").value(recipient.getId()))
                .andExpect(jsonPath("$.data.questions[0].answers[0].author.id").value(asker.getId()));
    }

    @Test
    void rejectsUnauthorizedAndInvalidAnswers() throws Exception {
        Long questionId = createQuestion();
        String path = "/api/v1/groups/{groupId}/questions/{questionId}/answers";
        String answer = "{\"content\":\"좋아요\"}";
        unauthenticatedMockMvc.perform(post(path, group.getId(), questionId)
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post(path, group.getId(), questionId)
                        .with(jwt().jwt(builder -> builder.subject(outsider.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(path, group.getId(), questionId)
                        .with(jwt().jwt(builder -> builder.subject(otherMember.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(path, group.getId(), questionId)
                        .with(jwt().jwt(builder -> builder.subject(recipient.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"  \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(path, group.getId(), questionId)
                        .with(jwt().jwt(builder -> builder.subject(recipient.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"" + "가".repeat(501) + "\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(path, group.getId(), questionId + 1000)
                        .with(jwt().jwt(builder -> builder.subject(recipient.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isNotFound());

        groupMemberJpaRepository.delete(groupMemberJpaRepository.findByGroupIdAndUserId(group.getId(), recipient.getId()).orElseThrow());
        groupMemberJpaRepository.flush();
        mockMvc.perform(post(path, group.getId(), questionId)
                        .with(jwt().jwt(builder -> builder.subject(recipient.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content(answer))
                .andExpect(status().isForbidden());
    }
}
