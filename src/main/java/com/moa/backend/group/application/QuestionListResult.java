package com.moa.backend.group.application;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class QuestionListResult {
    private final List<QuestionResult> questions;
}
