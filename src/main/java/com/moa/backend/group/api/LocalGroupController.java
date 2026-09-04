package com.moa.backend.group.api;

import com.moa.backend.common.api.ApiResponse;
import com.moa.backend.group.application.GroupFeedResult;
import com.moa.backend.group.application.GroupListResult;
import com.moa.backend.group.application.LocalGroupManagementService;
import com.moa.backend.group.application.LocalGroupQueryService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("local")
@RequestMapping("/api/v1/groups")
@Tag(name = "그룹")
public class LocalGroupController {
    private final LocalGroupManagementService localGroupManagementService;
    private final LocalGroupQueryService localGroupQueryService;

    public LocalGroupController(LocalGroupManagementService localGroupManagementService, LocalGroupQueryService localGroupQueryService) {
        this.localGroupManagementService = localGroupManagementService;
        this.localGroupQueryService = localGroupQueryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "새 그룹 생성")
    ApiResponse<GroupListResult.Group> createGroup(@Valid @RequestBody CreateGroupRequest request) {
        return ApiResponse.success(localGroupManagementService.createGroup(request.getName()));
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
}
