package com.moa.backend.group.api;

import com.moa.backend.common.api.ApiResponse;
import com.moa.backend.group.application.CommentListResult;
import com.moa.backend.group.application.CommentResult;
import com.moa.backend.group.application.LocalFriendPostCommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("local")
@RequestMapping("/api/v1/groups/{groupId}/posts/{postId}/comments")
@Tag(name = "친구 피드 댓글")
@SecurityRequirement(name = "bearerAuth")
public class LocalFriendPostCommentController {
    private final LocalFriendPostCommentService localFriendPostCommentService;

    public LocalFriendPostCommentController(LocalFriendPostCommentService localFriendPostCommentService) {
        this.localFriendPostCommentService = localFriendPostCommentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "친구 글 댓글 등록", description = "현재 그룹 멤버만 친구 글에 텍스트 댓글을 등록할 수 있습니다.")
    ApiResponse<CommentResult> createComment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("groupId") Long groupId,
            @PathVariable("postId") Long postId,
            @Valid @RequestBody CreateCommentRequest request
    ) {
        return ApiResponse.success(localFriendPostCommentService.createComment(userId(jwt), groupId, postId, request.getContent()));
    }

    @GetMapping
    @Operation(summary = "친구 글 댓글 목록 조회", description = "현재 그룹 멤버에게 댓글을 작성 시간순으로 반환합니다. 시간은 UTC ISO-8601 형식입니다.")
    ApiResponse<CommentListResult> getComments(@AuthenticationPrincipal Jwt jwt, @PathVariable("groupId") Long groupId, @PathVariable("postId") Long postId) {
        return ApiResponse.success(localFriendPostCommentService.getComments(userId(jwt), groupId, postId));
    }

    @PatchMapping("/{commentId}")
    @Operation(summary = "내 댓글 수정", description = "현재 그룹 멤버인 댓글 작성자만 내용을 수정할 수 있습니다.")
    ApiResponse<CommentResult> updateComment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("groupId") Long groupId,
            @PathVariable("postId") Long postId,
            @PathVariable("commentId") Long commentId,
            @Valid @RequestBody UpdateCommentRequest request
    ) {
        return ApiResponse.success(localFriendPostCommentService.updateComment(userId(jwt), groupId, postId, commentId, request.getContent()));
    }

    @DeleteMapping("/{commentId}")
    @Operation(
            summary = "내 댓글 삭제",
            description = "현재 그룹 멤버인 댓글 작성자만 삭제할 수 있으며 삭제한 댓글은 즉시 목록과 피드 댓글 수에서 제외됩니다."
    )
    ApiResponse<Void> deleteComment(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("groupId") Long groupId,
            @PathVariable("postId") Long postId,
            @PathVariable("commentId") Long commentId
    ) {
        localFriendPostCommentService.deleteComment(userId(jwt), groupId, postId, commentId);
        return ApiResponse.success(null);
    }

    private Long userId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
