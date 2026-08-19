package com.moa.backend.personalfeed.application;

import java.time.LocalDate;

public record RepresentativeEmotionResult(
        LocalDate recordDate,
        Long postId
) {
}
