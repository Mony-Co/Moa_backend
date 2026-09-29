package com.moa.backend.auth.application;

import com.moa.backend.personalfeed.infrastructure.persistence.AppUserEntity;
import com.moa.backend.personalfeed.infrastructure.persistence.AppUserJpaRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KakaoUserRegistrationService {
    private final AppUserJpaRepository appUserJpaRepository;

    public KakaoUserRegistrationService(AppUserJpaRepository appUserJpaRepository) {
        this.appUserJpaRepository = appUserJpaRepository;
    }

    @Transactional
    public RegisteredUser registerOrUpdate(KakaoAccount account) {
        Optional<AppUserEntity> existing = appUserJpaRepository.findByKakaoId(account.getId());
        AppUserEntity user = existing.orElseGet(() -> AppUserEntity.create(account.getId(), account.getNickname()));
        user.updateKakaoProfile(account.getNickname(), account.getProfileImageUrl());
        AppUserEntity saved = appUserJpaRepository.saveAndFlush(user);
        return new RegisteredUser(UserResult.from(saved), existing.isEmpty());
    }

    @Transactional(readOnly = true)
    public Optional<UserResult> findByKakaoId(String kakaoId) {
        return appUserJpaRepository.findByKakaoId(kakaoId).map(UserResult::from);
    }

    @Transactional(readOnly = true)
    public Optional<UserResult> findById(Long id) {
        return appUserJpaRepository.findById(id).map(UserResult::from);
    }

    public static class RegisteredUser {
        private final UserResult user;
        private final boolean newUser;

        public RegisteredUser(UserResult user, boolean newUser) {
            this.user = user;
            this.newUser = newUser;
        }

        public UserResult getUser() {
            return user;
        }

        public boolean isNewUser() {
            return newUser;
        }
    }
}
