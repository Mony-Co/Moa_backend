package com.moa.backend.group.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;

class QuestionRecipientMigrationTest {
    @Test
    void preservesLegacyAnswerTableWhileCreatingResponseTable() throws SQLException {
        String url = "jdbc:h2:mem:legacy_answers_" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";
        try (Connection connection = DriverManager.getConnection(url, "sa", ""); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE QUESTION_ANSWER (QUESTION_ANSWER_ID BIGINT PRIMARY KEY)");
            statement.executeUpdate("INSERT INTO QUESTION_ANSWER (QUESTION_ANSWER_ID) VALUES (1)");
        }

        Flyway flyway = Flyway.configure().dataSource(url, "sa", "").baselineOnMigrate(true).baselineVersion("0")
                .locations("classpath:db/migration").load();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(6);
        try (Connection connection = DriverManager.getConnection(url, "sa", ""); Statement statement = connection.createStatement()) {
            try (var legacy = statement.executeQuery("SELECT COUNT(*) FROM QUESTION_ANSWER")) {
                legacy.next();
                assertThat(legacy.getInt(1)).isEqualTo(1);
            }
            try (var responses = statement.executeQuery("SELECT COUNT(*) FROM QUESTION_RESPONSE")) {
                responses.next();
                assertThat(responses.getInt(1)).isZero();
            }
        }
    }

    @Test
    void createsQuestionAndUniqueRecipientsWithForeignKeys() throws SQLException {
        String url = "jdbc:h2:mem:question_migration_" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";
        Flyway flyway = Flyway.configure().dataSource(url, "sa", "").locations("classpath:db/migration").load();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(6);

        try (Connection connection = DriverManager.getConnection(url, "sa", ""); Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO \"USER\" (KAKAO_ID, NICKNAME, THEME, CREATED_AT, UPDATED_AT) "
                    + "VALUES ('test', '테스트 사용자', 'PERSONAL', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO QUESTION (GROUP_ID, USER_ID, CONTENT, CREATED_AT, UPDATED_AT) VALUES (1, 1, '질문', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO QUESTION_RECIPIENT (QUESTION_ID, USER_ID) VALUES (1, 1)");
            assertThatThrownBy(() -> statement.executeUpdate("INSERT INTO QUESTION_RECIPIENT (QUESTION_ID, USER_ID) VALUES (1, 1)"))
                    .isInstanceOfSatisfying(SQLException.class, exception -> assertThat(exception.getSQLState()).isEqualTo("23505"));
            assertThatThrownBy(() -> statement.executeUpdate("INSERT INTO QUESTION_RECIPIENT (QUESTION_ID, USER_ID) VALUES (1, 999)"))
                    .isInstanceOf(SQLException.class);
            statement.executeUpdate("INSERT INTO QUESTION_RESPONSE (QUESTION_ID, USER_ID, CONTENT, CREATED_AT) VALUES (1, 1, '답변', CURRENT_TIMESTAMP)");
            assertThatThrownBy(() -> statement.executeUpdate("INSERT INTO QUESTION_RESPONSE (QUESTION_ID, USER_ID, CONTENT, CREATED_AT) VALUES (1, 1, '중복 답변', CURRENT_TIMESTAMP)"))
                    .isInstanceOfSatisfying(SQLException.class, exception -> assertThat(exception.getSQLState()).isEqualTo("23505"));
        }
    }
}
