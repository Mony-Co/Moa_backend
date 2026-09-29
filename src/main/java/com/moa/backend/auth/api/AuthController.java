package com.moa.backend.auth.api;

import com.moa.backend.auth.application.KakaoLoginService;
import com.moa.backend.auth.application.LoginResult;
import com.moa.backend.auth.application.UserResult;
import com.moa.backend.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "인증")
public class AuthController {
    private final KakaoLoginService kakaoLoginService;

    public AuthController(KakaoLoginService kakaoLoginService) {
        this.kakaoLoginService = kakaoLoginService;
    }

    @PostMapping("/kakao")
    @Operation(summary = "카카오 액세스 토큰으로 로그인", description = "카카오 SDK에서 발급한 액세스 토큰을 서버에서 검증하고 Moa JWT를 발급합니다.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "로그인 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "요청값 오류"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "유효하지 않은 카카오 토큰"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "502", description = "카카오 서비스 오류")
    })
    ApiResponse<LoginResult> login(@Valid @RequestBody KakaoLoginRequest request) {
        return ApiResponse.success(kakaoLoginService.login(request.getAccessToken()));
    }

    @GetMapping("/me")
    @Operation(summary = "현재 로그인 사용자 조회", security = @SecurityRequirement(name = "bearerAuth"))
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "사용자 조회 성공"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Moa JWT가 없거나 유효하지 않음"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "사용자 없음")
    })
    ApiResponse<UserResult> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.success(kakaoLoginService.getCurrentUser(Long.valueOf(jwt.getSubject())));
    }
}
