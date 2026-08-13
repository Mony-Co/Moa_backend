package com.moa.backend.personalfeed.infrastructure;

import java.time.LocalDate;
import java.util.List;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("local")
public class LocalDemoPersonalFeedInitializer implements ApplicationRunner {
    private static final String DEMO_KAKAO_ID = "local-demo-user";

    private final JdbcTemplate jdbcTemplate;

    public LocalDemoPersonalFeedInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        long userId = upsertDemoUser();
        deletePreviousDemoPosts(userId);

        LocalDate today = LocalDate.now();
        long joyPostId = insertPost(
                userId,
                "JOY",
                "[개발용] 오랜만에 산책을 하며 햇살을 충분히 느꼈다. 가벼운 기분으로 하루를 시작한다.",
                today
        );
        addTags(userId, joyPostId, List.of("산책", "일상"));

        long calmPostId = insertPost(
                userId,
                "CALM",
                "[개발용] 잠깐 쉬어가며 차 한 잔을 마셨다. 복잡했던 마음이 조금 정리됐다.",
                today.minusDays(2)
        );
        addTags(userId, calmPostId, List.of("휴식", "마음"));

        long tiredPostId = insertPost(
                userId,
                "TIRED",
                "[개발용] 할 일이 많았지만 필요한 것부터 하나씩 마무리했다.",
                today.minusDays(5)
        );
        addTags(userId, tiredPostId, List.of("기록", "하루"));
    }

    private long upsertDemoUser() {
        List<Long> userIds = jdbcTemplate.queryForList(
                "SELECT id FROM app_user WHERE kakao_id = ?",
                Long.class,
                DEMO_KAKAO_ID
        );
        if (!userIds.isEmpty()) {
            long userId = userIds.getFirst();
            jdbcTemplate.update(
                    """
                    UPDATE app_user
                       SET nickname = ?,
                           last_selected_theme = 'PERSONAL',
                           updated_at = CURRENT_TIMESTAMP
                     WHERE id = ?
                    """,
                    "개발용 은정",
                    userId
            );
            return userId;
        }

        jdbcTemplate.update(
                """
                INSERT INTO app_user (kakao_id, nickname, last_selected_theme)
                VALUES (?, ?, 'PERSONAL')
                """,
                DEMO_KAKAO_ID,
                "개발용 은정"
        );
        return jdbcTemplate.queryForObject(
                "SELECT id FROM app_user WHERE kakao_id = ?",
                Long.class,
                DEMO_KAKAO_ID
        );
    }

    private void deletePreviousDemoPosts(long userId) {
        jdbcTemplate.update(
                """
                DELETE FROM post_tag
                 WHERE post_id IN (
                    SELECT id
                      FROM post
                     WHERE author_id = ?
                       AND content LIKE '[개발용]%'
                 )
                """,
                userId
        );
        jdbcTemplate.update(
                """
                DELETE FROM post
                 WHERE author_id = ?
                   AND content LIKE '[개발용]%'
                """,
                userId
        );
    }

    private long insertPost(
            long userId,
            String emotionCode,
            String content,
            LocalDate recordDate
    ) {
        Long emotionId = jdbcTemplate.queryForObject(
                "SELECT id FROM emotion WHERE code = ?",
                Long.class,
                emotionCode
        );
        if (emotionId == null) {
            throw new IllegalStateException("개발용 감정을 찾을 수 없습니다.");
        }

        jdbcTemplate.update(
                """
                INSERT INTO post (
                    author_id, emotion_id, post_type, content, record_date
                ) VALUES (?, ?, 'PERSONAL', ?, ?)
                """,
                userId,
                emotionId,
                content,
                recordDate
        );
        Long postId = jdbcTemplate.queryForObject(
                """
                SELECT id
                  FROM post
                 WHERE author_id = ?
                   AND content = ?
                   AND record_date = ?
                 ORDER BY id DESC
                 LIMIT 1
                """,
                Long.class,
                userId,
                content,
                recordDate
        );
        if (postId == null) {
            throw new IllegalStateException("개발용 감정 기록을 생성하지 못했습니다.");
        }
        return postId;
    }

    private void addTags(long userId, long postId, List<String> tagNames) {
        for (String tagName : tagNames) {
            List<Long> tagIds = jdbcTemplate.queryForList(
                    "SELECT id FROM tag WHERE owner_id = ? AND name = ?",
                    Long.class,
                    userId,
                    tagName
            );
            long tagId;
            if (tagIds.isEmpty()) {
                jdbcTemplate.update(
                        "INSERT INTO tag (owner_id, name) VALUES (?, ?)",
                        userId,
                        tagName
                );
                tagId = jdbcTemplate.queryForObject(
                        "SELECT id FROM tag WHERE owner_id = ? AND name = ?",
                        Long.class,
                        userId,
                        tagName
                );
            } else {
                tagId = tagIds.getFirst();
            }
            jdbcTemplate.update(
                    """
                    INSERT INTO post_tag (post_id, tag_id)
                    VALUES (?, ?)
                    """,
                    postId,
                    tagId
            );
        }
    }
}
