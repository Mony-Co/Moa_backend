package com.moa.backend.personalfeed.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdatePersonalPostRequest {
    @NotBlank(message = "감정을 선택해 주세요.")
    private String emotionCode;

    @Size(max = 2000, message = "게시글은 2,000자 이하로 입력해 주세요.")
    private String content;

    @NotNull(message = "태그 목록이 필요합니다.")
    @Size(max = 8, message = "태그는 최대 8개까지 입력할 수 있어요.")
    private List<@NotBlank(message = "태그 내용이 필요합니다.") @Size(max = 30, message = "태그는 30자 이하로 입력해 주세요.") String> tags;

    @Size(max = 2000, message = "사진 주소가 너무 깁니다.")
    private String photoUrl;

}
