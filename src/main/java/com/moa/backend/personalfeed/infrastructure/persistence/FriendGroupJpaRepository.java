package com.moa.backend.personalfeed.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FriendGroupJpaRepository extends JpaRepository<FriendGroupEntity, Long> {
    boolean existsByInviteCode(String inviteCode);
}
