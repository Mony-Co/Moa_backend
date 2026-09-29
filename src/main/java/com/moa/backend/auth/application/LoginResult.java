package com.moa.backend.auth.application;

import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class LoginResult {
    private final String accessToken;
    private final String tokenType;
    private final Instant expiresAt;
    private final boolean newUser;
    private final UserResult user;
}
