package com.confhub.common;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.db.SqlErrors;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.exception.DataAccessException;
import com.confhub.user.dao.UserDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 数据库专项测试：直接走 SQL/JDBC，验证约束、外键、触发器、事务回滚和防注入。
 * 与 Service 测试互补：这里不经过业务层校验，专门确认数据库最后一道防线。
 */
@SpringBootTest
@ActiveProfiles("test")
class DatabaseConstraintIntegrationTest {

    private static final String USER_PREFIX = "db_test_";
    private static final String PAPER_PREFIX = "DB-TEST-";

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    private String userEmail;
    private long userId;

    @BeforeEach
    void setUp() {
        userEmail = USER_PREFIX + UUID.randomUUID() + "@example.com";
        userId = jdbcHelper.inTransaction(connection ->
                userDao.insert(connection, userEmail, "not-a-real-hash"));
    }

    @AfterEach
    void cleanup() {
        jdbcHelper.withConnection(connection -> {
            exec(connection, "delete from admin_alerts where title like 'db_test_%'");
            exec(connection, "delete from notices where title like 'db_test_%'");
            exec(connection, "delete from attendee_registrations where email like 'db_test_%'");
            exec(connection, "delete from papers where paper_no like '" + PAPER_PREFIX + "%'");
            exec(connection, "delete from users where email like '" + USER_PREFIX + "%'");
            return null;
        });
    }

    @Test
    void duplicateEmailIsRejectedByUniqueIndex() {
        DataAccessException error = assertThrows(DataAccessException.class, () ->
                jdbcHelper.inTransaction(connection ->
                        userDao.insert(connection, userEmail, "another-hash")));
        assertTrue(SqlErrors.isUniqueViolation(error), "应命中 users.email 唯一约束");
    }

    @Test
    void duplicatePaperNoIsRejectedByUniqueIndex() {
        String paperNo = PAPER_PREFIX + "NO" + shortId();
        insertPaper(paperNo, "DRAFT");

        DataAccessException error = assertThrows(DataAccessException.class,
                () -> insertPaper(paperNo, "DRAFT"));
        assertEquals("23505", sqlState(error));
    }

    @Test
    void invalidPaperTypeIsRejectedByForeignKey() {
        DataAccessException error = assertThrows(DataAccessException.class, () ->
                jdbcHelper.inTransaction(connection -> {
                    String sql = "insert into papers (paper_no, submitter_id, type_code, status) " +
                            "values (?, ?, 'NO_SUCH_TYPE', 'DRAFT')";
                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.setString(1, PAPER_PREFIX + "FK" + shortId());
                        statement.setLong(2, userId);
                        statement.executeUpdate();
                    }
                    return null;
                }));
        assertEquals("23503", sqlState(error), "应命中 papers.type_code 外键");
    }

    @Test
    void paperFileSizeCheckRejectsZeroAndOversize() {
        long paperId = insertPaper(PAPER_PREFIX + "FS" + shortId(), "DRAFT");

        DataAccessException zero = assertThrows(DataAccessException.class,
                () -> insertMainFile(paperId, 0));
        assertEquals("23514", sqlState(zero), "size_bytes > 0");

        DataAccessException tooLarge = assertThrows(DataAccessException.class,
                () -> insertMainFile(paperId, 10485761));
        assertEquals("23514", sqlState(tooLarge), "size_bytes <= 10MB");
    }

    @Test
    void onlyOneMainFilePerPaper() {
        long paperId = insertPaper(PAPER_PREFIX + "MF" + shortId(), "DRAFT");
        insertMainFile(paperId, 100);

        DataAccessException error = assertThrows(DataAccessException.class,
                () -> insertMainFile(paperId, 200));
        assertEquals("23505", sqlState(error), "应命中部分唯一索引 uk_paper_main_file");
    }

    @Test
    void attendeeTypeCheckIsEnforced() {
        DataAccessException error = assertThrows(DataAccessException.class, () ->
                jdbcHelper.inTransaction(connection -> {
                    String sql = "insert into attendee_registrations " +
                            "(name, email, attendee_type) values ('测试', ?, 'VIP')";
                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.setString(1, USER_PREFIX + "attendee_" + shortId() + "@example.com");
                        statement.executeUpdate();
                    }
                    return null;
                }));
        assertEquals("23514", sqlState(error), "应命中 attendee_type CHECK");
    }

    @Test
    void noticePeriodCheckIsEnforced() {
        DataAccessException error = assertThrows(DataAccessException.class, () ->
                jdbcHelper.inTransaction(connection -> {
                    String sql = "insert into notices (title, valid_from, valid_until) " +
                            "values ('db_test_notice', '2026-12-31 00:00:00', '2026-01-01 00:00:00')";
                    try (PreparedStatement statement = connection.prepareStatement(sql)) {
                        statement.executeUpdate();
                    }
                    return null;
                }));
        assertEquals("23514", sqlState(error), "应命中 notices 有效期 CHECK");
    }

    @Test
    void duplicateReviewAssignmentIsRejected() {
        long paperId = insertPaper(PAPER_PREFIX + "RA" + shortId(), "DRAFT");
        long roundId = jdbcHelper.inTransaction(connection -> {
            String sql = "insert into review_rounds " +
                    "(paper_id, round_no, status, required_reviewers) values (?, 1, 'DRAFT', 2)";
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, paperId);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    assertTrue(keys.next());
                    return keys.getLong(1);
                }
            }
        });

        insertAssignment(roundId, userId);
        DataAccessException error = assertThrows(DataAccessException.class,
                () -> insertAssignment(roundId, userId));
        assertEquals("23505", sqlState(error), "应命中 (round_id, reviewer_id) 唯一约束");
    }

    @Test
    void submitTriggerRejectsIncompletePaper() {
        long paperId = insertPaper(PAPER_PREFIX + "TR" + shortId(), "DRAFT");
        jdbcHelper.inTransaction(connection -> {
            exec(connection, "update papers set title_zh = '标题', title_en = 'Title', " +
                    "abstract_zh = '摘要', abstract_en = 'Abstract' where id = " + paperId);
            exec(connection, "insert into paper_authors " +
                    "(paper_id, seq_no, name, email, is_corresponding, corresponding_order) " +
                    "values (" + paperId + ", 1, '作者', 'author@example.com', true, 1)");
            exec(connection, "insert into paper_keywords " +
                    "(paper_id, seq_no, keyword_zh, keyword_en) " +
                    "values (" + paperId + ", 1, '数据库', 'database'), " +
                    "(" + paperId + ", 2, '查询优化', 'query optimization')");
            insertMainFile(connection, paperId, 100);
            return null;
        });

        DataAccessException error = assertThrows(DataAccessException.class, () ->
                jdbcHelper.inTransaction(connection -> {
                    exec(connection, "update papers set status = 'SUBMITTED' " +
                            "where id = " + paperId);
                    return null;
                }));
        assertEquals("P0001", sqlState(error), "应命中 validate_paper_submission");

        String status = jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select status from papers where id = ?")) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    assertTrue(resultSet.next());
                    return resultSet.getString(1);
                }
            }
        });
        assertEquals("DRAFT", status, "触发器失败后状态必须回滚");
    }

    @Test
    void transactionRollsBackOnRuntimeException() {
        String email = USER_PREFIX + "rollback_" + UUID.randomUUID() + "@example.com";

        assertThrows(BusinessException.class, () ->
                jdbcHelper.<Void>inTransaction(connection -> {
                    userDao.insert(connection, email, "hash");
                    throw new BusinessException(400, "模拟业务异常");
                }));

        Optional<?> found = jdbcHelper.withConnection(connection ->
                userDao.findByEmail(connection, email));
        assertFalse(found.isPresent(), "事务回滚后用户不应存在");
    }

    @Test
    void injectionPayloadIsTreatedAsLiteral() {
        // 预编译参数会把整段输入当字符串，不会拼接成 SQL
        String payload = "' or 1=1 --";
        Optional<?> byPayload = jdbcHelper.withConnection(connection ->
                userDao.findByEmail(connection, payload));
        assertFalse(byPayload.isPresent());

        Optional<?> byEmailPlusPayload = jdbcHelper.withConnection(connection ->
                userDao.findByEmail(connection, userEmail + "' or '1'='1"));
        assertFalse(byEmailPlusPayload.isPresent());
    }

    private long insertPaper(String paperNo, String status) {
        return jdbcHelper.inTransaction(connection -> {
            String sql = "insert into papers (paper_no, submitter_id, type_code, status) " +
                    "values (?, ?, 'RESEARCH', ?)";
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, paperNo);
                statement.setLong(2, userId);
                statement.setString(3, status);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    assertTrue(keys.next());
                    return keys.getLong(1);
                }
            }
        });
    }

    private void insertMainFile(long paperId, long sizeBytes) {
        jdbcHelper.inTransaction(connection -> {
            insertMainFile(connection, paperId, sizeBytes);
            return null;
        });
    }

    private void insertMainFile(java.sql.Connection connection, long paperId, long sizeBytes)
            throws SQLException {
        String sql = "insert into paper_files " +
                "(paper_id, file_type, original_name, stored_path, size_bytes) " +
                "values (?, 'MAIN', 'a.pdf', ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, paperId);
            statement.setString(2, "papers/" + paperId + "/" + UUID.randomUUID() + ".pdf");
            statement.setLong(3, sizeBytes);
            statement.executeUpdate();
        }
    }

    private void insertAssignment(long roundId, long reviewerId) {
        jdbcHelper.inTransaction(connection -> {
            String sql = "insert into review_assignments " +
                    "(round_id, reviewer_id, status) values (?, ?, 'ASSIGNED')";
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, roundId);
                statement.setLong(2, reviewerId);
                statement.executeUpdate();
            }
            return null;
        });
    }

    private void exec(java.sql.Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    private String shortId() {
        return UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private String sqlState(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SQLException sqlException) {
                return sqlException.getSQLState();
            }
            current = current.getCause();
        }
        return null;
    }
}
