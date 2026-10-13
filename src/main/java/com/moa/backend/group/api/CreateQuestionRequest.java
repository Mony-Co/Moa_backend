package com.moa.backend.group.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateQuestionRequest {
    @NotBlank(message = "질문 내용을 입력해 주세요.")
    @Size(max = 300, message = "질문은 300자 이하로 입력해 주세요.")
    private String content;

    @NotEmpty(message = "질문을 받을 친구를 선택해 주세요.")
    @Size(max = 4, message = "질문 대상은 최대 4명까지 선택할 수 있어요.")
    private List<@NotNull(message = "질문 대상 ID가 필요합니다.") Long> recipientIds;
}
