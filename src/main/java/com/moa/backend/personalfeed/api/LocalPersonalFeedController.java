package com.moa.backend.personalfeed.api;

import com.moa.backend.common.api.ApiResponse;
import com.moa.backend.personalfeed.application.LocalPersonalFeedQueryService;
import com.moa.backend.personalfeed.application.LocalRepresentativeEmotionService;
import com.moa.backend.personalfeed.application.PersonalFeedResult;
import com.moa.backend.personalfeed.application.RepresentativeEmotionResult;
import java.time.LocalDate;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@RestController
@Profile("local")
@RequestMapping("/api/v1/personal-feed")
public class LocalPersonalFeedController {
    private final LocalPersonalFeedQueryService localPersonalFeedQueryService;
    private final LocalRepresentativeEmotionService localRepresentativeEmotionService;

    public LocalPersonalFeedController(
            LocalPersonalFeedQueryService localPersonalFeedQueryService,
            LocalRepresentativeEmotionService localRepresentativeEmotionService
    ) {
        this.localPersonalFeedQueryService = localPersonalFeedQueryService;
        this.localRepresentativeEmotionService = localRepresentativeEmotionService;
    }

    @GetMapping
    ApiResponse<PersonalFeedResult> getPersonalFeed(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate endDate
    ) {
        return ApiResponse.success(
                localPersonalFeedQueryService.getPersonalFeed(startDate, endDate)
        );
    }

    @PutMapping("/posts/{postId}/representative-emotion")
    ApiResponse<RepresentativeEmotionResult> selectRepresentativeEmotion(
            @PathVariable Long postId
    ) {
        return ApiResponse.success(
                localRepresentativeEmotionService.selectRepresentativeEmotion(postId)
        );
    }
}
