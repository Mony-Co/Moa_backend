package com.moa.backend.auth.application;

public interface KakaoAccountClient {
    KakaoAccount getAccount(String accessToken);
}
