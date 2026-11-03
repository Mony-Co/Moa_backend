package com.moa.backend.group.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateQuestionAnswerRequest {
    @NotBlank(message = "답변 내용을 입력해 주세요.")
    @Size(max = 500, message = "답변은 500자 이하로 입력해 주세요.")
    private String content;
}
