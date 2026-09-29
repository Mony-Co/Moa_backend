package com.moa.backend.group.api;

import com.moa.backend.common.api.ApiResponse;
import com.moa.backend.group.application.GroupFeedResult;
import com.moa.backend.group.application.GroupListResult;
import com.moa.backend.group.application.FriendPostPhotoResult;
import com.moa.backend.group.application.LocalFriendPostManagementService;
import com.moa.backend.group.application.LocalGroupManagementService;
import com.moa.backend.group.application.LocalGroupQueryService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Profile("local")
@RequestMapping("/api/v1/groups")
@Tag(name = "그룹")
public class LocalGroupController {
    private final LocalGroupManagementService localGroupManagementService;
    private final LocalGroupQueryService localGroupQueryService;
    private final LocalFriendPostManagementService localFriendPostManagementService;

    public LocalGroupController(
            LocalGroupManagementService localGroupManagementService,
            LocalGroupQueryService localGroupQueryService,
            LocalFriendPostManagementService localFriendPostManagementService
    ) {
        this.localGroupManagementService = localGroupManagementService;
        this.localGroupQueryService = localGroupQueryService;
        this.localFriendPostManagementService = localFriendPostManagementService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "새 그룹 생성")
    ApiResponse<GroupListResult.Group> createGroup(@Valid @RequestBody CreateGroupRequest request) {
        return ApiResponse.success(localGroupManagementService.createGroup(request.getName()));
    }

    @PostMapping("/join")
    @Operation(summary = "초대 코드로 그룹 참여")
    ApiResponse<GroupListResult.Group> joinGroup(@Valid @RequestBody JoinGroupRequest request) {
        return ApiResponse.success(localGroupManagementService.joinGroupByInviteCode(request.getInviteCode()));
    }

    @PostMapping("/{groupId}/posts")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "그룹 공유 글 또는 감정 공유 작성")
    ApiResponse<Long> createFriendPost(@PathVariable("groupId") Long groupId, @Valid @RequestBody CreateFriendPostRequest request) {
        return ApiResponse.success(localFriendPostManagementService.createFriendPost(
                groupId,
                request.getEmotionCode(),
                request.getContent(),
                request.getTags(),
                request.getPhotoUrl()
        ));
    }

    @PatchMapping("/{groupId}/posts/{postId}")
    @Operation(summary = "내 그룹 공유 글 수정", description = "현재 그룹 멤버인 작성자만 감정, 내용, 태그를 수정할 수 있습니다.")
    ApiResponse<Void> updateFriendPost(@PathVariable("groupId") Long groupId, @PathVariable("postId") Long postId, @Valid @RequestBody UpdateFriendPostRequest request) {
        localFriendPostManagementService.updateFriendPost(groupId, postId, request.getEmotionCode(), request.getContent(), request.getTags());
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{groupId}/posts/{postId}")
    @Operation(summary = "내 그룹 공유 글 삭제", description = "현재 그룹 멤버인 작성자만 삭제할 수 있습니다. 삭제한 글은 피드에서 제외됩니다.")
    ApiResponse<Void> deleteFriendPost(@PathVariable("groupId") Long groupId, @PathVariable("postId") Long postId) {
        localFriendPostManagementService.deleteFriendPost(groupId, postId);
        return ApiResponse.success(null);
    }

    @DeleteMapping("/{groupId}/posts/{postId}/photo")
    @Operation(summary = "내 그룹 공유 글 사진 삭제")
    ApiResponse<Void> deleteFriendPostPhoto(@PathVariable("groupId") Long groupId, @PathVariable("postId") Long postId) {
        localFriendPostManagementService.deleteFriendPostPhoto(groupId, postId);
        return ApiResponse.success(null);
    }

    @PostMapping(path = "/{groupId}/posts/{postId}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "그룹 공유 글 사진 업로드")
    ApiResponse<FriendPostPhotoResult> uploadFriendPostPhoto(
            @PathVariable("groupId") Long groupId,
            @PathVariable("postId") Long postId,
            @RequestParam("photo") MultipartFile photo) {
        return ApiResponse.success(localFriendPostManagementService.uploadFriendPostPhoto(groupId, postId, photo));
    }

    @GetMapping("/{groupId}/posts/{postId}/photo/{fileName:.+}")
    @Operation(summary = "그룹 공유 글 사진 조회")
    ResponseEntity<Resource> getFriendPostPhoto(
            @PathVariable("groupId") Long groupId,
            @PathVariable("postId") Long postId,
            @PathVariable("fileName") String fileName) {
        LocalFriendPostManagementService.FriendPostPhotoFile photo = localFriendPostManagementService.loadFriendPostPhoto(groupId, postId, fileName);
        return ResponseEntity.ok()
                .contentType(photo.getContentType())
                .body(photo.getResource());
    }

    @DeleteMapping("/{groupId}")
    @Operation(summary = "그룹 나가기")
    ApiResponse<Void> leaveGroup(@PathVariable("groupId") Long groupId) {
        localGroupManagementService.leaveGroup(groupId);
        return ApiResponse.success(null);
    }

    @GetMapping
    @Operation(summary = "내 그룹 목록 조회")
    ApiResponse<GroupListResult> getGroups() {
        return ApiResponse.success(localGroupQueryService.getGroups());
    }

    @GetMapping("/{groupId}/feed")
    @Operation(summary = "그룹 공유 피드 조회")
    ApiResponse<GroupFeedResult> getGroupFeed(@PathVariable("groupId") Long groupId) {
        return ApiResponse.success(localGroupQueryService.getGroupFeed(groupId));
    }

    @GetMapping("/{groupId}/tags/recommendations")
    @Operation(summary = "그룹에서 자주 사용한 태그 추천")
    ApiResponse<List<String>> getRecommendedTags(@PathVariable("groupId") Long groupId) {
        return ApiResponse.success(localGroupQueryService.getRecommendedTags(groupId));
    }
}
