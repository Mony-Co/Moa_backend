package com.moa.backend.group.api;

import com.moa.backend.common.api.ApiResponse;
import com.moa.backend.group.application.LocalQuestionService;
import com.moa.backend.group.application.QuestionListResult;
import com.moa.backend.group.application.QuestionResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("local")
@RequestMapping("/api/v1/groups/{groupId}/questions")
@Tag(name = "그룹 질문")
@SecurityRequirement(name = "bearerAuth")
public class LocalQuestionController {
    private final LocalQuestionService localQuestionService;

    public LocalQuestionController(LocalQuestionService localQuestionService) {
        this.localQuestionService = localQuestionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "그룹 멤버에게 질문 등록",
            description = "현재 그룹 멤버가 본인을 제외한 멤버 1~4명을 선택해 질문합니다. 질문은 그룹 전체에 공개됩니다."
    )
    ApiResponse<QuestionResult> createQuestion(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable("groupId") Long groupId,
            @Valid @RequestBody CreateQuestionRequest request
    ) {
        return ApiResponse.success(localQuestionService.createQuestion(Long.valueOf(jwt.getSubject()), groupId, request.getContent(), request.getRecipientIds()));
    }

    @GetMapping
    @Operation(
            summary = "그룹 질문 목록 조회",
            description = "현재 그룹 멤버만 질문과 질문 대상자를 조회할 수 있습니다. 생성 시간은 UTC ISO-8601로 반환합니다."
    )
    ApiResponse<QuestionListResult> getQuestions(@AuthenticationPrincipal Jwt jwt, @PathVariable("groupId") Long groupId) {
        return ApiResponse.success(localQuestionService.getQuestions(Long.valueOf(jwt.getSubject()), groupId));
    }
}
