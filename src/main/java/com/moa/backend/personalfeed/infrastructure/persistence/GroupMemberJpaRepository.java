package com.moa.backend.personalfeed.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupMemberJpaRepository extends JpaRepository<GroupMemberEntity, Long> {
    @EntityGraph(attributePaths = {"group", "user"})
    @Query("""
            select groupMember
              from GroupMemberEntity groupMember
             where groupMember.user.id = :userId
             order by groupMember.group.createdAt desc, groupMember.group.id desc
            """)
    List<GroupMemberEntity> findGroupsByUserId(@Param("userId") Long userId);

    @EntityGraph(attributePaths = {"group", "user"})
    List<GroupMemberEntity> findByGroupIdIn(List<Long> groupIds);

    @EntityGraph(attributePaths = {"group", "user"})
    List<GroupMemberEntity> findByGroupIdOrderByCreatedAtAsc(Long groupId);

    long countByGroupId(Long groupId);

    Optional<GroupMemberEntity> findByGroupIdAndUserId(Long groupId, Long userId);

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select member from GroupMemberEntity member where member.group.id = :groupId and member.user.id in :userIds order by member.user.id")
    List<GroupMemberEntity> lockMembersForQuestion(@Param("groupId") Long groupId, @Param("userIds") List<Long> userIds);

}
