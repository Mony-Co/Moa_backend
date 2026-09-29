package com.moa.backend.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class KakaoLoginRequest {
    @NotBlank(message = "카카오 액세스 토큰을 입력해 주세요.")
    @Size(max = 4096, message = "카카오 액세스 토큰이 너무 깁니다.")
    private String accessToken;
}
