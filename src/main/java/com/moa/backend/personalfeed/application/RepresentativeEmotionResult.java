package com.moa.backend.personalfeed.application;

import lombok.AllArgsConstructor;
import lombok.Getter;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class RepresentativeEmotionResult {
    private final LocalDate recordDate;
    private final Long postId;
}
