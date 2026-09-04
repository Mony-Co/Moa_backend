package com.moa.backend.personalfeed.api;

import com.moa.backend.common.api.ApiResponse;
import com.moa.backend.personalfeed.application.LocalPersonalFeedQueryService;
import com.moa.backend.personalfeed.application.LocalPersonalPostManagementService;
import com.moa.backend.personalfeed.application.LocalRepresentativeEmotionService;
import com.moa.backend.personalfeed.application.PersonalFeedResult;
import com.moa.backend.personalfeed.application.RepresentativeEmotionResult;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("local")
@RequestMapping("/api/v1/personal-feed")
public class LocalPersonalFeedController {
        private final LocalPersonalFeedQueryService localPersonalFeedQueryService;
        private final LocalRepresentativeEmotionService localRepresentativeEmotionService;
        private final LocalPersonalPostManagementService localPersonalPostManagementService;

        public LocalPersonalFeedController(
                        LocalPersonalFeedQueryService localPersonalFeedQueryService,
                        LocalRepresentativeEmotionService localRepresentativeEmotionService,
                        LocalPersonalPostManagementService localPersonalPostManagementService) {
                this.localPersonalFeedQueryService = localPersonalFeedQueryService;
                this.localRepresentativeEmotionService = localRepresentativeEmotionService;
                this.localPersonalPostManagementService = localPersonalPostManagementService;
        }

        @GetMapping
        ApiResponse<PersonalFeedResult> getPersonalFeed(
                        @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
                return ApiResponse.success(
                                localPersonalFeedQueryService.getPersonalFeed(startDate, endDate));
        }

        @GetMapping("/tags/recommendations")
        ApiResponse<List<String>> getRecommendedTags() {
                return ApiResponse.success(localPersonalFeedQueryService.getRecommendedTags());
        }

        @PutMapping("/posts/{postId}/representative-emotion")
        ApiResponse<RepresentativeEmotionResult> selectRepresentativeEmotion(
                        @PathVariable("postId") Long postId) {
                return ApiResponse.success(
                                localRepresentativeEmotionService.selectRepresentativeEmotion(postId));
        }

        @DeleteMapping("/posts/{postId}/representative-emotion")
        ApiResponse<Void> clearRepresentativeEmotion(@PathVariable("postId") Long postId) {
                localRepresentativeEmotionService.clearRepresentativeEmotion(postId);
                return ApiResponse.success(null);
        }

        @PostMapping("/posts")
        @ResponseStatus(HttpStatus.CREATED)
        ApiResponse<Long> createPersonalPost(
                        @Valid @RequestBody CreatePersonalPostRequest request) {
                return ApiResponse.success(localPersonalPostManagementService.createPersonalPost(
                                request.getEmotionCode(),
                                request.getContent(),
                                request.getTags(),
                                request.getPhotoUrl()));
        }

        @PatchMapping("/posts/{postId}")
        ApiResponse<Void> updatePersonalPost(
                        @PathVariable("postId") Long postId,
                        @Valid @RequestBody UpdatePersonalPostRequest request) {
                localPersonalPostManagementService.updatePersonalPost(
                                postId,
                                request.getEmotionCode(),
                                request.getContent(),
                                request.getTags(),
                                request.getPhotoUrl());
                return ApiResponse.success(null);
        }

        @DeleteMapping("/posts/{postId}")
        ApiResponse<Void> deletePersonalPost(@PathVariable("postId") Long postId) {
                localPersonalPostManagementService.delete(postId);
                return ApiResponse.success(null);
        }
}
