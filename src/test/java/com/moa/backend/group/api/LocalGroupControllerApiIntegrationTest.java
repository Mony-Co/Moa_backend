package com.moa.backend.group.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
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
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "local"})
@Transactional
class LocalGroupControllerApiIntegrationTest {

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
    private EntityManager entityManager;

    @Autowired
    private WebApplicationContext webApplicationContext;

    private MockMvc unauthenticatedMockMvc;
    private Long currentUserId;

    @BeforeEach
    void setUp() {
        currentUserId = appUserJpaRepository.save(AppUserEntity.create("test-user", "테스트 사용자")).getId();
        unauthenticatedMockMvc = mockMvc;
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .apply(springSecurity())
                .defaultRequest(get("/").with(jwt().jwt(builder -> builder.subject(currentUserId.toString()))))
                .build();
    }

    @Test
    void rejectsGroupRequestsWithoutALogin() throws Exception {
        unauthenticatedMockMvc.perform(get("/api/v1/groups"))
                .andExpect(status().isUnauthorized());
        unauthenticatedMockMvc.perform(post("/api/v1/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"새 그룹\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void savesMultipleReactionTypesAndCancelsOnlyTheSelectedType() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAREACT"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, currentUser, "오늘의 기록", Instant.now()));
        String path = "/api/v1/groups/{groupId}/posts/{postId}/reaction";

        mockMvc.perform(post(path, group.getId(), post.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"LIKE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.myReactionTypes[0]").value("LIKE"))
                .andExpect(jsonPath("$.data.reactionCount").value(1));
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(jsonPath("$.data.posts[0].myReactionTypes[0]").value("LIKE"))
                .andExpect(jsonPath("$.data.posts[0].reactionCount").value(1));

        mockMvc.perform(post(path, group.getId(), post.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"CHEER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.myReactionTypes[0]").value("LIKE"))
                .andExpect(jsonPath("$.data.myReactionTypes[1]").value("CHEER"))
                .andExpect(jsonPath("$.data.reactionCount").value(2))
                .andExpect(jsonPath("$.data.reactionCounts.LIKE").value(1))
                .andExpect(jsonPath("$.data.reactionCounts.CHEER").value(1));
        mockMvc.perform(post(path, group.getId(), post.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"CHEER\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.myReactionTypes[0]").value("LIKE"))
                .andExpect(jsonPath("$.data.myReactionTypes.length()").value(1))
                .andExpect(jsonPath("$.data.reactionCount").value(1));
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(jsonPath("$.data.posts[0].myReactionTypes[0]").value("LIKE"))
                .andExpect(jsonPath("$.data.posts[0].myReactionTypes.length()").value(1))
                .andExpect(jsonPath("$.data.posts[0].reactionCount").value(1));
    }

    @Test
    void rejectsReactionFromNonMemberOrForPersonalPostOrInvalidType() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("친구 그룹", "MOAREACTDENIED"));
        PostEntity friendPost = postJpaRepository.save(PostEntity.createFriend(group, currentUser, "공유 글", Instant.now()));
        PostEntity personalPost = postJpaRepository.save(PostEntity.createPersonal(currentUser, "개인 글", Instant.now()));
        String path = "/api/v1/groups/{groupId}/posts/{postId}/reaction";

        mockMvc.perform(post(path, group.getId(), friendPost.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"LIKE\"}"))
                .andExpect(status().isForbidden());
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        mockMvc.perform(post(path, group.getId(), personalPost.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"LIKE\"}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(post(path, group.getId(), friendPost.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"UNKNOWN\"}"))
                .andExpect(status().isBadRequest());
        unauthenticatedMockMvc.perform(post(path, group.getId(), friendPost.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"LIKE\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void showsReactionCountToAnotherMemberWithoutShowingMySelectionAndBlocksFormerMember() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        AppUserEntity otherUser = appUserJpaRepository.save(AppUserEntity.create("other-reaction-user", "다른 멤버"));
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("친구 그룹", "MOAREACTMEMBER"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, otherUser));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, otherUser, "공유 글", Instant.now()));

        mockMvc.perform(post("/api/v1/groups/{groupId}/posts/{postId}/reaction", group.getId(), post.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"HUG\"}"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId())
                        .with(jwt().jwt(builder -> builder.subject(otherUser.getId().toString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts[0].reactionCount").value(1))
                .andExpect(jsonPath("$.data.posts[0].myReactionTypes").isEmpty());

        groupMemberJpaRepository.delete(groupMemberJpaRepository.findByGroupIdAndUserId(group.getId(), currentUserId).orElseThrow());
        groupMemberJpaRepository.flush();
        mockMvc.perform(post("/api/v1/groups/{groupId}/posts/{postId}/reaction", group.getId(), post.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reactionType\":\"LIKE\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void doesNotExposeAnotherUsersGroupsOrFeed() throws Exception {
        AppUserEntity otherUser = appUserJpaRepository.save(AppUserEntity.create("other-user", "다른 사용자"));
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("다른 사용자의 그룹", "MOAOTHER"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, otherUser));

        mockMvc.perform(get("/api/v1/groups"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groups").isEmpty());
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GROUP_ACCESS_DENIED"));
    }

    @Test
    void createsAGroupAndAddsTheCurrentUserAsItsFirstMember() throws Exception {
        mockMvc.perform(post("/api/v1/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"새 친구 그룹"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").isNumber())
                .andExpect(jsonPath("$.data.name").value("새 친구 그룹"))
                .andExpect(jsonPath("$.data.inviteCode").isString())
                .andExpect(jsonPath("$.data.members[0].nickname").value("테스트 사용자"));
    }

    @Test
    void rejectsAGroupCreationRequestWithoutAName() throws Exception {
        mockMvc.perform(post("/api/v1/groups")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.fields.name").value("그룹 이름을 입력해 주세요."));
    }

    @Test
    void createsAGroupPostForTheCurrentMember() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAPOST1"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));

        mockMvc.perform(post("/api/v1/groups/{groupId}/posts", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":"joy","content":"오늘의 그룹 기록","tags":["산책","친구"],"photoUrl":"https://example.com/photo.jpg"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data").isNumber());

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts[0].emotionCode").value("JOY"))
                .andExpect(jsonPath("$.data.posts[0].content").value("오늘의 그룹 기록"))
                .andExpect(jsonPath("$.data.posts[0].photoUrl").value("https://example.com/photo.jpg"))
                .andExpect(jsonPath("$.data.posts[0].tags[0]").value("산책"));

        mockMvc.perform(get("/api/v1/groups/{groupId}/tags/recommendations", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0]").value("산책"));
    }

    @Test
    void ownerCanUpdateAndDeleteFriendPost() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAEDIT"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        String createdPost = mockMvc.perform(post("/api/v1/groups/{groupId}/posts", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":"joy","content":"수정 전","tags":["처음"]}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long postId = Long.valueOf(createdPost.replaceAll(".*\\\"data\\\":(\\d+).*", "$1"));

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(patch("/api/v1/groups/{groupId}/posts/{postId}", group.getId(), postId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":"sadness","content":"수정 후","tags":["변경"]}
                                """))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts[0].authorOwned").value(true))
                .andExpect(jsonPath("$.data.posts[0].emotionCode").value("SADNESS"))
                .andExpect(jsonPath("$.data.posts[0].content").value("수정 후"))
                .andExpect(jsonPath("$.data.posts[0].tags[0]").value("변경"));

        mockMvc.perform(delete("/api/v1/groups/{groupId}/posts/{postId}", group.getId(), postId))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(jsonPath("$.data.posts").isEmpty());
        mockMvc.perform(delete("/api/v1/groups/{groupId}/posts/{postId}", group.getId(), postId))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletingFriendPostRemovesCommentsAndReactions() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOARELATED"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, currentUser, "함께한 글", Instant.now()));
        entityManager.flush();
        entityManager.createNativeQuery("insert into COMMENT (GROUP_ID, POST_ID, USER_ID, CONTENT, CREATED_AT, UPDATED_AT) values (?, ?, ?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
                .setParameter(1, group.getId()).setParameter(2, post.getId()).setParameter(3, currentUser.getId()).setParameter(4, "응원해요").executeUpdate();
        entityManager.createNativeQuery("insert into REACTION (POST_ID, USER_ID, CREATED_AT, UPDATED_AT) values (?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
                .setParameter(1, post.getId()).setParameter(2, currentUser.getId()).executeUpdate();
        entityManager.clear();

        mockMvc.perform(delete("/api/v1/groups/{groupId}/posts/{postId}", group.getId(), post.getId()))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        assertThat(postJpaRepository.findById(post.getId())).isEmpty();
        assertThat(((Number) entityManager.createNativeQuery("select count(*) from COMMENT where POST_ID = ?")
                .setParameter(1, post.getId()).getSingleResult()).longValue()).isZero();
        assertThat(((Number) entityManager.createNativeQuery("select count(*) from REACTION where POST_ID = ?")
                .setParameter(1, post.getId()).getSingleResult()).longValue()).isZero();
    }

    @Test
    void showsLegacyReactionWithoutATypeInTheTotalCount() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("친구 그룹", "MOALEGACYREACT"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, currentUser, "예전 공유 글", Instant.now()));
        entityManager.flush();
        entityManager.createNativeQuery("insert into REACTION (POST_ID, USER_ID, CREATED_AT, UPDATED_AT) values (?, ?, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)")
                .setParameter(1, post.getId()).setParameter(2, currentUserId).executeUpdate();
        entityManager.clear();

        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts[0].reactionCount").value(1))
                .andExpect(jsonPath("$.data.posts[0].reactionCounts").isEmpty())
                .andExpect(jsonPath("$.data.posts[0].myReactionTypes").isEmpty());
    }

    @Test
    void otherMemberCannotUpdateOrDeleteFriendPost() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        AppUserEntity otherUser = appUserJpaRepository.save(AppUserEntity.create("other-user", "다른 멤버"));
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAOTHER"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, otherUser));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, otherUser, "다른 사람 글", Instant.now()));

        mockMvc.perform(patch("/api/v1/groups/{groupId}/posts/{postId}", group.getId(), post.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":"joy","content":"침범","tags":[]}
                                """))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/groups/{groupId}/posts/{postId}", group.getId(), post.getId()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(jsonPath("$.data.posts[0].authorOwned").value(false));
    }

    @Test
    void formerMemberCannotDeleteOwnFriendPost() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAFORMER"));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, currentUser, "남겨진 글", Instant.now()));

        mockMvc.perform(delete("/api/v1/groups/{groupId}/posts/{postId}", group.getId(), post.getId()))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsInvalidFriendPostUpdate() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAINVALID"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, currentUser, "기존 글", Instant.now()));

        mockMvc.perform(patch("/api/v1/groups/{groupId}/posts/{postId}", group.getId(), post.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":" ","content":"수정","tags":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.emotionCode").value("감정을 선택해 주세요."));
    }

    @Test
    void uploadsAndServesAPhotoForItsGroupPost() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAPHOTO"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));

        String createdPost = mockMvc.perform(post("/api/v1/groups/{groupId}/posts", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":"joy","content":"사진이 있는 공유 글","tags":[]}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long postId = Long.valueOf(createdPost.replaceAll(".*\\\"data\\\":(\\d+).*", "$1"));
        MockMultipartFile photo = new MockMultipartFile(
                "photo",
                "friend.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                new byte[]{1, 2, 3}
        );

        String uploadedPhoto = mockMvc.perform(multipart("/api/v1/groups/{groupId}/posts/{postId}/photo", group.getId(), postId)
                        .file(photo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.photoUrl").isString())
                .andReturn()
                .getResponse()
                .getContentAsString();
        String photoUrl = uploadedPhoto.replaceAll(".*\\\"photoUrl\\\":\\\"([^\\\"]+)\\\".*", "$1");

        mockMvc.perform(get("/api/v1" + photoUrl))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(new byte[]{1, 2, 3}));
    }

    @Test
    void rejectsUploadingAnUnsupportedFriendPostPhoto() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAPHOTOFAIL"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        String createdPost = mockMvc.perform(post("/api/v1/groups/{groupId}/posts", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":"joy","content":"사진이 있는 공유 글","tags":[]}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        Long postId = Long.valueOf(createdPost.replaceAll(".*\\\"data\\\":(\\d+).*", "$1"));
        MockMultipartFile invalidPhoto = new MockMultipartFile("photo", "friend.gif", MediaType.IMAGE_GIF_VALUE, new byte[]{1});

        mockMvc.perform(multipart("/api/v1/groups/{groupId}/posts/{postId}/photo", group.getId(), postId)
                        .file(invalidPhoto))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void ownerCanRemoveFriendPostPhotoWithoutDeletingThePost() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAPHOTOREMOVE"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, currentUser, "사진 수정", Instant.now()));
        post.updatePhotoUrl("https://example.com/old-photo.jpg");
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(delete("/api/v1/groups/{groupId}/posts/{postId}/photo", group.getId(), post.getId()))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(jsonPath("$.data.posts[0].photoUrl").isEmpty())
                .andExpect(jsonPath("$.data.posts[0].content").value("사진 수정"));
    }

    @Test
    void rejectsUploadingAPhotoWhenTheCurrentUserIsNotAGroupMember() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("비공개 그룹", "MOAPHOTODENIED"));
        PostEntity post = postJpaRepository.save(PostEntity.createFriend(group, currentUser, "접근할 수 없는 글", Instant.now()));
        MockMultipartFile photo = new MockMultipartFile(
                "photo",
                "friend.jpg",
                MediaType.IMAGE_JPEG_VALUE,
                new byte[]{1, 2, 3}
        );

        mockMvc.perform(multipart("/api/v1/groups/{groupId}/posts/{postId}/photo", group.getId(), post.getId())
                        .file(photo))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GROUP_ACCESS_DENIED"));
    }

    @Test
    void rejectsCreatingAPostForAGroupTheCurrentUserDoesNotBelongTo() throws Exception {
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("비공개 그룹", "MOAPRIVATE"));

        mockMvc.perform(post("/api/v1/groups/{groupId}/posts", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":"joy","content":"접근하면 안 되는 기록","tags":[]}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GROUP_ACCESS_DENIED"));
    }

    @Test
    void createsAnEmotionShareWhenTheContentIsEmpty() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAEMOTION"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));

        mockMvc.perform(post("/api/v1/groups/{groupId}/posts", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":"calm","content":" ","tags":[]}
                                """))
                .andExpect(status().isCreated());

        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.posts[0].emotionCode").value("CALM"))
                .andExpect(jsonPath("$.data.posts[0].content").isEmpty());
    }

    @Test
    void rejectsCreatingAPostWithoutAnEmotion() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOAEMPTY"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));

        mockMvc.perform(post("/api/v1/groups/{groupId}/posts", group.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emotionCode":" ","content":"내용","tags":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.emotionCode").value("감정을 선택해 주세요."));
    }

    @Test
    void joinsGroupByInviteCodeAndReturnsTheCurrentMemberList() throws Exception {
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOA12345"));

        mockMvc.perform(post("/api/v1/groups/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":" moa12345 "}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(group.getId()))
                .andExpect(jsonPath("$.data.name").value("함께하는 친구들"))
                .andExpect(jsonPath("$.data.members[0].nickname").value("테스트 사용자"));
    }

    @Test
    void rejectsAnUnknownInviteCode() throws Exception {
        mockMvc.perform(post("/api/v1/groups/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":"MOA404"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("GROUP_NOT_FOUND"));
    }

    @Test
    void rejectsJoiningAGroupTheCurrentUserAlreadyBelongsTo() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOA11111"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));

        mockMvc.perform(post("/api/v1/groups/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":"MOA11111"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROUP_ALREADY_JOINED"));
    }

    @Test
    void rejectsJoiningAFullGroup() throws Exception {
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOA55555"));
        for (int index = 0; index < 5; index++) {
            AppUserEntity member = appUserJpaRepository.save(AppUserEntity.create("member-" + index, "멤버" + index));
            groupMemberJpaRepository.save(GroupMemberEntity.create(group, member));
        }

        mockMvc.perform(post("/api/v1/groups/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":"MOA55555"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("GROUP_FULL"));
    }

    @Test
    void rejectsAJoinRequestWithoutAnInviteCode() throws Exception {
        mockMvc.perform(post("/api/v1/groups/join")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.inviteCode").value("초대 코드를 입력해 주세요."));
    }

    @Test
    void leavesAGroupAndPreventsFurtherFeedAccess() throws Exception {
        AppUserEntity currentUser = appUserJpaRepository.findById(currentUserId).orElseThrow();
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOALEAVE"));
        groupMemberJpaRepository.save(GroupMemberEntity.create(group, currentUser));

        mockMvc.perform(delete("/api/v1/groups/{groupId}", group.getId()))
                .andExpect(status().isOk());

        assertThat(groupMemberJpaRepository.existsByGroupIdAndUserId(group.getId(), currentUser.getId())).isFalse();
        mockMvc.perform(get("/api/v1/groups/{groupId}/feed", group.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GROUP_ACCESS_DENIED"));
    }

    @Test
    void rejectsLeavingAGroupTheCurrentUserDoesNotBelongTo() throws Exception {
        FriendGroupEntity group = friendGroupJpaRepository.save(FriendGroupEntity.create("함께하는 친구들", "MOANOMEMBER"));

        mockMvc.perform(delete("/api/v1/groups/{groupId}", group.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("GROUP_ACCESS_DENIED"));
    }
}
