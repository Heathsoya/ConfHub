package com.confhub.admin.stats;

import com.confhub.admin.stats.dto.AdminStatsResponse;
import com.confhub.admin.stats.service.AdminStatsService;
import com.confhub.common.db.JdbcHelper;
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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AdminStatsServiceIntegrationTest {

    @Autowired
    private AdminStatsService adminStatsService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    private long authorId;
    private long reviewerId;
    private long paperId;

    @BeforeEach
    void setUp() {
        authorId = createUser("paper_test_stats_author_" + UUID.randomUUID() + "@example.com");
        reviewerId = createUser("paper_test_stats_reviewer_" + UUID.randomUUID() + "@example.com");

        paperId = jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "insert into papers (paper_no, submitter_id, type_code, title_zh, title_en, " +
                            "abstract_zh, abstract_en, status, submitted_at) " +
                            "values (?, ?, 'RESEARCH', '统计论文', 'Stats Paper', 'a', 'b', " +
                            "'SUBMITTED', current_timestamp)",
                    Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, "ST-" + UUID.randomUUID().toString().substring(0, 12));
                statement.setLong(2, authorId);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    return keys.getLong(1);
                }
            }
        });

        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement role = connection.prepareStatement(
                    "insert into user_roles (user_id, role) values (?, 'REVIEWER')")) {
                role.setLong(1, reviewerId);
                role.executeUpdate();
            }
            try (PreparedStatement profile = connection.prepareStatement(
                    "insert into user_profiles (user_id, real_name, work_unit) values (?, ?, ?)")) {
                profile.setLong(1, reviewerId);
                profile.setString(2, "统计专家");
                profile.setString(3, "某大学");
                profile.executeUpdate();
            }
            try (PreparedStatement reviewer = connection.prepareStatement(
                    "insert into reviewer_profiles (user_id, max_papers, available) values (?, 5, true)")) {
                reviewer.setLong(1, reviewerId);
                reviewer.executeUpdate();
            }
            long roundId;
            try (PreparedStatement round = connection.prepareStatement(
                    "insert into review_rounds (paper_id, round_no, status, published_by, published_at) " +
                            "values (?, 1, 'PUBLISHED', ?, current_timestamp)",
                    Statement.RETURN_GENERATED_KEYS)) {
                round.setLong(1, paperId);
                round.setLong(2, authorId);
                round.executeUpdate();
                try (ResultSet keys = round.getGeneratedKeys()) {
                    keys.next();
                    roundId = keys.getLong(1);
                }
            }
            try (PreparedStatement assignment = connection.prepareStatement(
                    "insert into review_assignments " +
                            "(round_id, reviewer_id, assigned_by, status, is_auto) " +
                            "values (?, ?, ?, 'ASSIGNED', false)")) {
                assignment.setLong(1, roundId);
                assignment.setLong(2, reviewerId);
                assignment.setLong(3, authorId);
                assignment.executeUpdate();
            }
            return null;
        });
    }

    @AfterEach
    void cleanup() {
        jdbcHelper.withConnection(connection -> {
            try (PreparedStatement papers = connection.prepareStatement(
                    "delete from papers where submitter_id in " +
                            "(select id from users where email like 'paper_test_%')")) {
                papers.executeUpdate();
            }
            try (PreparedStatement users = connection.prepareStatement(
                    "delete from users where email like 'paper_test_%'")) {
                users.executeUpdate();
            }
            return null;
        });
    }

    @Test
    void statsContainTrendDecisionAndReviewerLoad() {
        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement decision = connection.prepareStatement(
                    "update papers set decision = 'ACCEPTED', status = 'ACCEPTED', " +
                            "decided_by = ?, decided_at = current_timestamp where id = ?")) {
                decision.setLong(1, authorId);
                decision.setLong(2, paperId);
                decision.executeUpdate();
            }
            return null;
        });

        AdminStatsResponse stats = adminStatsService.stats();
        assertFalse(stats.getSubmissionTrend().isEmpty());
        assertTrue(stats.getSubmissionTrend().stream()
                .anyMatch(item -> item.getPaperCount() >= 1));
        assertTrue(stats.getDecisionStats().getDecidedCount() >= 1);
        assertTrue(stats.getDecisionStats().getAcceptedCount() >= 1);
        assertTrue(stats.getDecisionStats().getAcceptanceRate() > 0);

        assertTrue(stats.getReviewerLoad().stream()
                .anyMatch(item -> item.getReviewerId() == reviewerId
                        && item.getPendingCount() >= 1
                        && item.getLoadRank() >= 1));
    }

    private long createUser(String email) {
        return jdbcHelper.inTransaction(connection -> userDao.insert(connection, email, "test"));
    }
}
