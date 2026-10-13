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
    private FriendGroupEntity group;

    @BeforeEach
    void setUp() {
        asker = appUserJpaRepository.save(AppUserEntity.create("question-asker", "질문 작성자"));
        recipient = appUserJpaRepository.save(AppUserEntity.create("question-recipient", "받는 친구"));
        outsider = appUserJpaRepository.save(AppUserEntity.create("question-outsider", "그룹 밖 사용자"));
        group = friendGroupJpaRepository.save(FriendGroupEntity.create("질문 그룹", "QUESTION1"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, asker));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, recipient));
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
}
