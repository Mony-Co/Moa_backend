package com.moa.backend.group.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.CommentEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.CommentJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.FriendGroupJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.GroupMemberJpaRepository;
import com.moa.backend.personalfeed.infrastructure.persistence.PostEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.PostJpaRepository;
import jakarta.persistence.EntityManager;
import java.time.Instant;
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
class LocalFriendPostCommentControllerApiIntegrationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AppUserJpaRepository appUserJpaRepository;

    @Autowired
    private FriendGroupJpaRepository friendGroupJpaRepository;

    @Autowired
    private GroupMemberJpaRepository groupMemberJpaRepository;

    @Autowired
    private PostJpaRepository postJpaRepository;

    @Autowired
    private CommentJpaRepository commentJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc unauthenticatedMockMvc;
    private AppUserEntity currentUser;
    private AppUserEntity postAuthor;
    private AppUserEntity outsider;
    private FriendGroupEntity group;
    private PostEntity post;

    @BeforeEach
    void setUp() {
        currentUser = appUserJpaRepository.save(AppUserEntity.create("comment-user", "댓글 사용자"));
        postAuthor = appUserJpaRepository.save(AppUserEntity.create("comment-author", "글 작성자"));
        outsider = appUserJpaRepository.save(AppUserEntity.create("comment-outsider", "그룹 밖 사용자"));
        group = friendGroupJpaRepository.save(FriendGroupEntity.create("댓글 그룹", "COMMENT1"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, postAuthor));
        post = postJpaRepository.save(PostEntity.createFriend(group, postAuthor, "댓글을 남길 글", Instant.parse("2026-10-13T01:00:00Z")));

        unauthenticatedMockMvc = mockMvc;
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .defaultRequest(get("/").with(jwt().jwt(builder -> builder.subject(currentUser.getId().toString()))))
                .build();
    }

    @Test
    void createsListsUpdatesAndDeletesCommentsAndUpdatesFeedCount() throws Exception {
        String path = "/api/v1/groups/{groupId}/posts/{postId}/comments";
        mockMvc.perform(post(path, group.getId(), post.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"  첫 댓글  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.content").value("첫 댓글"))
                .andExpect(jsonPath("$.data.author.nickname").value("댓글 사용자"))
                .andExpect(jsonPath("$.data.authorOwned").value(true))
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty());
        mockMvc.perform(post(path, group.getId(), post.getId())
                        .with(jwt().jwt(builder -> builder.subject(postAuthor.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"두 번째 댓글\"}"))
                .andExpect(status().isCreated());

        entityManager.flush();
        entityManager.clear();
        CommentEntity firstComment = commentJpaRepository.findByGroupIdAndPostId(group.getId(), post.getId()).getFirst();
        mockMvc.perform(get(path, group.getId(), post.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.comments[0].content").value("첫 댓글"))
                .andExpect(jsonPath("$.data.comments[1].content").value("두 번째 댓글"));
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts[0].commentCount").value(2));

        mockMvc.perform(patch(path + "/{commentId}", group.getId(), post.getId(), firstComment.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"  수정한 댓글  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content").value("수정한 댓글"))
                .andExpect(jsonPath("$.data.updatedAt").isNotEmpty());
        mockMvc.perform(delete(path + "/{commentId}", group.getId(), post.getId(), firstComment.getId()))
                .andExpect(status().isOk());

        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get(path, group.getId(), post.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.comments.length()").value(1))
                .andExpect(jsonPath("$.data.comments[0].content").value("두 번째 댓글"));
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(jsonPath("$.data.posts[0].commentCount").value(1));
    }

    @Test
    void rejectsBlankCommentsAndCommentsOnPersonalPosts() throws Exception {
        String path = "/api/v1/groups/{groupId}/posts/{postId}/comments";
        mockMvc.perform(post(path, group.getId(), post.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.content").value("댓글 내용을 입력해 주세요."));

        PostEntity personalPost = postJpaRepository.save(PostEntity.createPersonal(currentUser, "개인 기록", Instant.now()));
        mockMvc.perform(post(path, group.getId(), personalPost.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"노출 시도\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));
        assertThat(commentJpaRepository.count()).isZero();
    }

    @Test
    void onlyTheCurrentMemberWhoAuthoredACommentCanUpdateOrDeleteIt() throws Exception {
        CommentEntity comment = commentJpaRepository.saveAndFlush(CommentEntity.create(group, post, currentUser, "내 댓글"));
        String path = "/api/v1/groups/{groupId}/posts/{postId}/comments/{commentId}";

        mockMvc.perform(patch(path, group.getId(), post.getId(), comment.getId())
                        .with(jwt().jwt(builder -> builder.subject(postAuthor.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"가로채기\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("COMMENT_ACCESS_DENIED"));
        mockMvc.perform(delete(path, group.getId(), post.getId(), comment.getId())
                        .with(jwt().jwt(builder -> builder.subject(postAuthor.getId().toString()))))
                .andExpect(status().isForbidden());

        groupMemberJpaRepository.delete(groupMemberJpaRepository.findByGroupIdAndUserId(group.getId(), currentUser.getId()).orElseThrow());
        groupMemberJpaRepository.flush();
        mockMvc.perform(get("/api/v1/groups/{groupId}/posts/{postId}/comments", group.getId(), post.getId()))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch(path, group.getId(), post.getId(), comment.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"탈퇴 뒤 수정\"}"))
                .andExpect(status().isForbidden());
        assertThat(commentJpaRepository.findById(comment.getId())).isPresent();
    }

    @Test
    void rejectsUnauthenticatedAndNonMemberCommentRequests() throws Exception {
        String path = "/api/v1/groups/{groupId}/posts/{postId}/comments";
        unauthenticatedMockMvc.perform(get(path, group.getId(), post.getId())).andExpect(status().isUnauthorized());
        unauthenticatedMockMvc.perform(post(path, group.getId(), post.getId()).contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"댓글\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get(path, group.getId(), post.getId()).with(jwt().jwt(builder -> builder.subject(outsider.getId().toString()))))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(path, group.getId(), post.getId())
                        .with(jwt().jwt(builder -> builder.subject(outsider.getId().toString())))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"그룹 밖 댓글\"}"))
                .andExpect(status().isForbidden());
    }
}
