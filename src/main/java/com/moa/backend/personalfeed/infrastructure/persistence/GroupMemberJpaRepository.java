package com.moa.backend.personalfeed.infrastructure.persistence;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupMemberJpaRepository extends JpaRepository<GroupMemberEntity, Long> {
    @EntityGraph(attributePaths = {"group", "user"})
    @Query("""
            select groupMember
              from GroupMemberEntity groupMember
             where groupMember.user.kakaoId = :kakaoId
             order by groupMember.group.createdAt desc, groupMember.group.id desc
            """)
    List<GroupMemberEntity> findGroupsByUserKakaoId(@Param("kakaoId") String kakaoId);

    @EntityGraph(attributePaths = {"group", "user"})
    List<GroupMemberEntity> findByGroupIdIn(List<Long> groupIds);

    boolean existsByGroupIdAndUserKakaoId(Long groupId, String kakaoId);
}
