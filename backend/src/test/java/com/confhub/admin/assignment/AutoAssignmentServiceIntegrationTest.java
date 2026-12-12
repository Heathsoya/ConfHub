package com.confhub.admin.assignment;

import com.confhub.admin.assignment.dto.AssignmentPolicyRequest;
import com.confhub.admin.assignment.dto.AutoAssignmentRunResult;
import com.confhub.admin.assignment.service.AutoAssignmentService;
import com.confhub.common.db.JdbcHelper;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperSaveRequest;
import com.confhub.paper.service.PaperFileService;
import com.confhub.paper.service.PaperService;
import com.confhub.user.dao.UserDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = "app.assignment.scan-interval-ms=3600000")
@ActiveProfiles("test")
class AutoAssignmentServiceIntegrationTest {

    private static final String USER_PREFIX = "auto_test_";

    @Autowired
    private AutoAssignmentService autoAssignmentService;

    @Autowired
    private PaperService paperService;

    @Autowired
    private PaperFileService paperFileService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    private long adminId;
    private long authorId;
    private String authorEmail;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        adminId = createUser(USER_PREFIX + "admin_" + UUID.randomUUID() + "@example.com");
        addRole(adminId, "ADMIN");
        authorId = createUser(USER_PREFIX + "author_" + UUID.randomUUID() + "@example.com");
        addRole(authorId, "AUTHOR");
        authorEmail = USER_PREFIX + "paper_author_" + UUID.randomUUID() + "@example.com";
        resetPolicy();
    }

    @AfterEach
    void cleanup() {
        for (Long paperId : paperIds) {
            try {
                paperFileService.deletePaperDirectory(paperId);
            } catch (RuntimeException ignored) {
                // 清理失败不影响测试
            }
        }
        jdbcHelper.withConnection(connection -> {
            for (Long paperId : paperIds) {
                exec(connection, "delete from notifications where related_type = 'PAPER' " +
                        "and related_id = " + paperId);
            }
            exec(connection, "delete from papers where submitter_id in " +
                    "(select id from users where email like '" + USER_PREFIX + "%')");
            exec(connection, "delete from mail_outbox where to_email like '"
                    + USER_PREFIX + "%'");
            exec(connection, "delete from users where email like '" + USER_PREFIX + "%'");
            return null;
        });
        resetPolicy();
    }

    @Test
    void runNowCreatesDraftAndIsIdempotent() {
        createReviewer();
        long paperId = createSubmittedPaper();
        updatePolicy(false, 30, 1, false);

        AutoAssignmentRunResult first = autoAssignmentService.runNow(adminId);
        assertEquals(1, first.papersScanned());
        assertEquals(1, first.roundsCreated());
        assertEquals(1, first.assignmentsCreated());
        assertEquals(0, first.published());
        assertEquals("SUBMITTED", paperStatus(paperId));
        assertEquals("DRAFT", latestRoundStatus(paperId));
        assertEquals(1, assignmentCount(paperId));

        AutoAssignmentRunResult second = autoAssignmentService.runNow(adminId);
        assertEquals(0, second.assignmentsCreated());
        assertEquals(1, latestRoundNo(paperId));
        assertEquals(1, assignmentCount(paperId));
    }

    @Test
    void autoPublishMovesPaperUnderReview() {
        createReviewer();
        long paperId = createSubmittedPaper();
        updatePolicy(false, 30, 1, true);

        AutoAssignmentRunResult result = autoAssignmentService.runNow(adminId);
        assertEquals(1, result.published());
        assertEquals("UNDER_REVIEW", paperStatus(paperId));
        assertEquals("PUBLISHED", latestRoundStatus(paperId));
    }

    @Test
    void shortageLeavesDraftAndCreatesAlert() {
        createReviewer();
        long paperId = createSubmittedPaper();
        updatePolicy(false, 30, 2, false);

        AutoAssignmentRunResult result = autoAssignmentService.runNow(adminId);
        assertEquals(1, result.shortages());
        assertEquals(0, result.published());
        assertEquals("SUBMITTED", paperStatus(paperId));
        assertEquals("DRAFT", latestRoundStatus(paperId));
        assertEquals(1, assignmentCount(paperId));
        assertTrue(alertCount(paperId) >= 1);
    }

    @Test
    void scheduledRunRespectsEnabledAndInterval() {
        createReviewer();
        long paperId = createSubmittedPaper();
        updatePolicy(false, 30, 1, false);
        assertNull(autoAssignmentService.runScheduledIfDue());

        updatePolicy(true, 30, 1, false);
        jdbcHelper.inTransaction(connection -> {
            exec(connection, "update auto_assignment_policy set last_run_at = current_timestamp " +
                    "where id = 1");
            return null;
        });
        assertNull(autoAssignmentService.runScheduledIfDue());

        jdbcHelper.inTransaction(connection -> {
            exec(connection, "update auto_assignment_policy set last_run_at = " +
                    "timestamp '2020-01-01 00:00:00' where id = 1");
            return null;
        });
        AutoAssignmentRunResult result = autoAssignmentService.runScheduledIfDue();
        assertNotNull(result);
        assertEquals(1, result.papersScanned());
        assertEquals(1, assignmentCount(paperId));
    }

    private void updatePolicy(boolean enabled, int interval, int required, boolean autoPublish) {
        AssignmentPolicyRequest request = new AssignmentPolicyRequest();
        request.setEnabled(enabled);
        request.setIntervalMinutes(interval);
        request.setRequiredReviewers(required);
        request.setAutoPublish(autoPublish);
        autoAssignmentService.updatePolicy(adminId, request);
    }

    private void resetPolicy() {
        jdbcHelper.inTransaction(connection -> {
            exec(connection, "update auto_assignment_policy set enabled = false, " +
                    "interval_minutes = 30, required_reviewers = 2, auto_publish = false, " +
                    "last_run_at = null, updated_by = null where id = 1");
            return null;
        });
    }

    private long createUser(String email) {
        return jdbcHelper.inTransaction(connection -> userDao.insert(connection, email, "test"));
    }

    private void addRole(long userId, String role) {
        jdbcHelper.inTransaction(connection -> {
            exec(connection, "insert into user_roles (user_id, role) values ("
                    + userId + ",'" + role + "')");
            return null;
        });
    }

    private void createReviewer() {
        long userId = createUser(USER_PREFIX + "reviewer_" + UUID.randomUUID() + "@example.com");
        addRole(userId, "REVIEWER");
        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement profile = connection.prepareStatement(
                    "insert into user_profiles (user_id, real_name, work_unit) " +
                            "values (?, '自动分配评审', '某大学')")) {
                profile.setLong(1, userId);
                profile.executeUpdate();
            }
            try (PreparedStatement reviewer = connection.prepareStatement(
                    "insert into reviewer_profiles (user_id, max_papers, available) " +
                            "values (?, 5, true)")) {
                reviewer.setLong(1, userId);
                reviewer.executeUpdate();
            }
            try (PreparedStatement keyword = connection.prepareStatement(
                    "insert into reviewer_keywords (reviewer_id, keyword_zh, keyword_en) " +
                            "values (?, '数据库', 'Database')")) {
                keyword.setLong(1, userId);
                keyword.executeUpdate();
            }
            return null;
        });
    }

    private long createSubmittedPaper() {
        PaperDetailResponse detail = paperService.createDraft(authorId, fullRequest());
        long paperId = detail.getId();
        paperIds.add(paperId);
        paperFileService.upload(authorId, paperId, "MAIN", pdf());
        paperService.submit(authorId, paperId);
        return paperId;
    }

    private String paperStatus(long paperId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select status from papers where id = ?")) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
        });
    }

    private String latestRoundStatus(long paperId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select status from review_rounds where paper_id = ? " +
                            "order by round_no desc limit 1")) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
        });
    }

    private int latestRoundNo(long paperId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select round_no from review_rounds where paper_id = ? " +
                            "order by round_no desc limit 1")) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getInt(1);
                }
            }
        });
    }

    private int assignmentCount(long paperId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select count(*) from review_assignments ra " +
                            "join review_rounds rr on rr.id = ra.round_id " +
                            "where rr.paper_id = ?")) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getInt(1);
                }
            }
        });
    }

    private int alertCount(long paperId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select count(*) from admin_alerts where related_paper_id = ?")) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getInt(1);
                }
            }
        });
    }

    private MockMultipartFile pdf() {
        return new MockMultipartFile("file", "main.pdf", "application/pdf",
                "hello".getBytes(StandardCharsets.UTF_8));
    }

    private PaperSaveRequest fullRequest() {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setTitleZh("自动分配测试论文");
        request.setTitleEn("Auto Assignment Test Paper");
        request.setAbstractZh("中文摘要");
        request.setAbstractEn("English abstract");

        PaperSaveRequest.Author author = new PaperSaveRequest.Author();
        author.setName("张三");
        author.setEmail(authorEmail);
        author.setCorresponding(true);
        author.setCorrespondingOrder(1);
        PaperSaveRequest.Affiliation affiliation = new PaperSaveRequest.Affiliation();
        affiliation.setAffiliationName("某大学");
        author.setAffiliations(List.of(affiliation));
        request.setAuthors(List.of(author));

        PaperSaveRequest.Keyword k1 = new PaperSaveRequest.Keyword();
        k1.setKeywordZh("数据库");
        k1.setKeywordEn("Database");
        PaperSaveRequest.Keyword k2 = new PaperSaveRequest.Keyword();
        k2.setKeywordZh("事务");
        k2.setKeywordEn("Transaction");
        PaperSaveRequest.Keyword k3 = new PaperSaveRequest.Keyword();
        k3.setKeywordZh("索引");
        k3.setKeywordEn("Index");
        request.setKeywords(List.of(k1, k2, k3));
        return request;
    }

    private void exec(java.sql.Connection connection, String sql) throws java.sql.SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }
}
