package com.moa.backend.auth.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class KakaoLoginService {
    private final KakaoAccountClient kakaoAccountClient;
    private final KakaoUserRegistrationService registrationService;
    private final MoaTokenService tokenService;

    public KakaoLoginService(KakaoAccountClient kakaoAccountClient, KakaoUserRegistrationService registrationService, MoaTokenService tokenService) {
        this.kakaoAccountClient = kakaoAccountClient;
        this.registrationService = registrationService;
        this.tokenService = tokenService;
    }

    public LoginResult login(String kakaoAccessToken) {
        KakaoAccount account = kakaoAccountClient.getAccount(kakaoAccessToken);
        KakaoUserRegistrationService.RegisteredUser registeredUser;
        try {
            registeredUser = registrationService.registerOrUpdate(account);
        } catch (DataIntegrityViolationException exception) {
            UserResult existing = registrationService.findByKakaoId(account.getId()).orElseThrow(() -> exception);
            registeredUser = new KakaoUserRegistrationService.RegisteredUser(existing, false);
        }

        MoaTokenService.IssuedToken token = tokenService.issue(registeredUser.getUser().getId());
        return new LoginResult(token.getValue(), "Bearer", token.getExpiresAt(), registeredUser.isNewUser(), registeredUser.getUser());
    }

    public UserResult getCurrentUser(Long id) {
        return registrationService.findById(id).orElseThrow(() -> new BusinessException(ErrorCode.USER_NOT_FOUND));
    }
}
