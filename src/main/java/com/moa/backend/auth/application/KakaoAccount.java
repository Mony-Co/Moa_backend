package com.moa.backend.auth.application;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class KakaoAccount {
    private final String id;
    private final String nickname;
    private final String profileImageUrl;
}
