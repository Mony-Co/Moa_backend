package com.moa.backend.personalfeed.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FriendGroupJpaRepository extends JpaRepository<FriendGroupEntity, Long> {
    boolean existsByInviteCode(String inviteCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<FriendGroupEntity> findByInviteCode(String inviteCode);
}
