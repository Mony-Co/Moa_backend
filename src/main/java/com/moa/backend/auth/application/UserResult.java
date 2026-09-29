package com.moa.backend.auth.application;

import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UserResult {
    private final Long id;
    private final String nickname;
    private final String profileImageUrl;

    public static UserResult from(AppUserEntity user) {
        return new UserResult(user.getId(), user.getNickname(), user.getProfileImageUrl());
    }
}
