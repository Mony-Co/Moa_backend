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
    void createsQuestionAndUniqueRecipientsWithForeignKeys() throws SQLException {
        String url = "jdbc:h2:mem:question_migration_" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";
        Flyway flyway = Flyway.configure().dataSource(url, "sa", "").locations("classpath:db/migration").load();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(5);

        try (Connection connection = DriverManager.getConnection(url, "sa", ""); Statement statement = connection.createStatement()) {
            statement.executeUpdate("INSERT INTO \"USER\" (KAKAO_ID, NICKNAME, THEME, CREATED_AT, UPDATED_AT) "
                    + "VALUES ('test', '테스트 사용자', 'PERSONAL', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO QUESTION (GROUP_ID, USER_ID, CONTENT, CREATED_AT, UPDATED_AT) VALUES (1, 1, '질문', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");
            statement.executeUpdate("INSERT INTO QUESTION_RECIPIENT (QUESTION_ID, USER_ID) VALUES (1, 1)");
            assertThatThrownBy(() -> statement.executeUpdate("INSERT INTO QUESTION_RECIPIENT (QUESTION_ID, USER_ID) VALUES (1, 1)"))
                    .isInstanceOfSatisfying(SQLException.class, exception -> assertThat(exception.getSQLState()).isEqualTo("23505"));
            assertThatThrownBy(() -> statement.executeUpdate("INSERT INTO QUESTION_RECIPIENT (QUESTION_ID, USER_ID) VALUES (1, 999)"))
                    .isInstanceOf(SQLException.class);
        }
    }
}
