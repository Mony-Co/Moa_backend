package com.moa.backend.personalfeed.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moa.backend.personalfeed.application.LocalPersonalPostManagementService;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "local"})
@Transactional
class LocalPersonalFeedControllerApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LocalPersonalPostManagementService personalPostManagementService;

    @Autowired
    private AppUserJpaRepository appUserJpaRepository;

    private Long currentUserId;
    private Long otherUserId;

    @BeforeEach
    void setUp() {
        currentUserId = appUserJpaRepository.save(AppUserEntity.create("test-user", "테스트 사용자")).getId();
        otherUserId = appUserJpaRepository.save(AppUserEntity.create("other-user", "다른 사용자")).getId();
    }

    @Test
    void rejectsPersonalFeedRequestsWithoutALogin() throws Exception {
        mockMvc.perform(get("/api/v1/personal-feed")
                        .param("startDate", LocalDate.now().toString())
                        .param("endDate", LocalDate.now().toString()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void returnsOnlyTheAuthenticatedUsersPersonalPosts() throws Exception {
        Long currentPostId = personalPostManagementService.createPersonalPost(currentUserId, "JOY", "내 기록", List.of(), null);
        personalPostManagementService.createPersonalPost(otherUserId, "CALM", "다른 사람의 기록", List.of(), null);

        mockMvc.perform(get("/api/v1/personal-feed")
                        .with(jwt().jwt(builder -> builder.subject(currentUserId.toString())))
                        .param("startDate", LocalDate.now().toString())
                        .param("endDate", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts[0].id").value(currentPostId))
                .andExpect(jsonPath("$.data.posts[1]").doesNotExist());
    }

    @Test
    void rejectsChangingAnotherUsersPersonalPost() throws Exception {
        Long otherPostId = personalPostManagementService.createPersonalPost(otherUserId, "JOY", "다른 사람의 기록", List.of(), null);

        mockMvc.perform(patch("/api/v1/personal-feed/posts/{postId}", otherPostId)
                        .with(jwt().jwt(builder -> builder.subject(currentUserId.toString())))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"emotionCode\":\"JOY\",\"content\":\"수정\",\"tags\":[]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));
        mockMvc.perform(put("/api/v1/personal-feed/posts/{postId}/representative-emotion", otherPostId)
                        .with(jwt().jwt(builder -> builder.subject(currentUserId.toString()))))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/v1/personal-feed/posts/{postId}", otherPostId)
                        .with(jwt().jwt(builder -> builder.subject(currentUserId.toString()))))
                .andExpect(status().isNotFound());
    }
}
