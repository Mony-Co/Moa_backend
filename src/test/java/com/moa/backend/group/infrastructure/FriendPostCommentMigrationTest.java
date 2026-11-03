package com.moa.backend.group.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class FriendPostCommentMigrationTest {
    @Test
    void preservesExistingCommentAndAllowsMultipleCommentsPerPost() throws SQLException {
        String url = "jdbc:h2:mem:comments_" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";
        try (Connection connection = DriverManager.getConnection(url, "sa", ""); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE COMMENT (GROUP_ID BIGINT NOT NULL, POST_ID BIGINT NOT NULL, USER_ID BIGINT NOT NULL, CONTENT TEXT NOT NULL, "
                    + "CREATED_AT TIMESTAMP WITH TIME ZONE NOT NULL, UPDATED_AT TIMESTAMP WITH TIME ZONE NOT NULL, CONSTRAINT COMMENT_PKEY PRIMARY KEY (GROUP_ID, POST_ID))");
            statement.executeUpdate("INSERT INTO COMMENT (GROUP_ID, POST_ID, USER_ID, CONTENT, CREATED_AT, UPDATED_AT) VALUES (1, 2, 3, '기존 댓글', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
        }
        Flyway flyway = Flyway.configure().dataSource(url, "sa", "").baselineOnMigrate(true).baselineVersion("0")
                .locations("classpath:db/migration").load();

        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(6);

        try (Connection connection = DriverManager.getConnection(url, "sa", ""); Statement statement = connection.createStatement()) {
            String insertComment = "INSERT INTO COMMENT (GROUP_ID, POST_ID, USER_ID, CONTENT, CREATED_AT, UPDATED_AT) "
                    + "VALUES (1, 2, 4, '새 댓글', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)";
            assertThat(statement.executeUpdate(insertComment)).isEqualTo(1);
            try (ResultSet result = statement.executeQuery("SELECT COUNT(*), COUNT(COMMENT_ID) FROM COMMENT WHERE GROUP_ID = 1 AND POST_ID = 2")) {
                result.next();
                assertThat(result.getLong(1)).isEqualTo(2);
                assertThat(result.getLong(2)).isEqualTo(2);
            }
        }
    }
}
