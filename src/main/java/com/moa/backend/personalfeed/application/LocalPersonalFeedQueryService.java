package com.moa.backend.personalfeed.application;

import com.moa.backend.common.exception.BusinessException;
import com.moa.backend.common.exception.ErrorCode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("local")
public class LocalPersonalFeedQueryService {
    private static final String DEMO_KAKAO_ID = "local-demo-user";

    private final JdbcTemplate jdbcTemplate;

    public LocalPersonalFeedQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public PersonalFeedResult getPersonalFeed(
            LocalDate startDate,
            LocalDate endDate
    ) {
        if (startDate.isAfter(endDate)) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }

        List<PersonalFeedResult.Post> posts = jdbcTemplate.query(
                """
                SELECT p.id,
                       u.id AS author_id,
                       u.nickname,
                       u.profile_image_url,
                       e.code AS emotion_code,
                       e.label AS emotion_label,
                       e.emoji AS emotion_emoji,
                       p.content,
                       p.photo_url,
                       p.record_date,
                       p.created_at
                  FROM post p
                  JOIN app_user u ON u.id = p.author_id
                  JOIN emotion e ON e.id = p.emotion_id
                 WHERE u.kakao_id = ?
                   AND p.post_type = 'PERSONAL'
                   AND p.deleted_at IS NULL
                   AND p.record_date BETWEEN ? AND ?
                 ORDER BY p.record_date DESC, p.created_at DESC
                """,
                (resultSet, rowNum) -> {
                    long postId = resultSet.getLong("id");
                    List<String> tags = jdbcTemplate.queryForList(
                            """
                            SELECT t.name
                              FROM post_tag pt
                              JOIN tag t ON t.id = pt.tag_id
                             WHERE pt.post_id = ?
                             ORDER BY t.name
                            """,
                            String.class,
                            postId
                    );
                    return new PersonalFeedResult.Post(
                            postId,
                            new PersonalFeedResult.Author(
                                    resultSet.getLong("author_id"),
                                    resultSet.getString("nickname"),
                                    resultSet.getString("profile_image_url")
                            ),
                            resultSet.getString("emotion_code"),
                            resultSet.getString("emotion_label"),
                            resultSet.getString("emotion_emoji"),
                            resultSet.getString("content"),
                            resultSet.getString("photo_url"),
                            tags,
                            resultSet.getObject("record_date", LocalDate.class),
                            resultSet.getTimestamp("created_at").toInstant()
                    );
                },
                DEMO_KAKAO_ID,
                startDate,
                endDate
        );

        return new PersonalFeedResult(startDate, endDate, posts);
    }
}
