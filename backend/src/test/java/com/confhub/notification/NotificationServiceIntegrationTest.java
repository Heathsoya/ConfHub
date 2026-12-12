package com.confhub.notification;

import com.confhub.admin.paper.dto.DecisionRequest;
import com.confhub.admin.paper.service.AdminPaperService;
import com.confhub.common.api.PageResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.notification.dto.NotificationItem;
import com.confhub.notification.service.NotificationService;
import com.confhub.paper.service.PaperService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class NotificationServiceIntegrationTest {

    private static final String USER_PREFIX = "notification_test_";
    private static final String PAPER_PREFIX = "NTEST-";

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    @Autowired
    private PaperService paperService;

    @Autowired
    private AdminPaperService adminPaperService;

    private long authorId;
    private long otherId;
    private long adminId;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        authorId = createUser("author");
        otherId = createUser("other");
        adminId = createUser("admin");
        jdbcHelper.inTransaction(connection -> {
            insertRole(connection, authorId, "AUTHOR");
            insertRole(connection, otherId, "AUTHOR");
            insertRole(connection, adminId, "ADMIN");
            return null;
        });
    }

    @AfterEach
    void cleanup() {
        jdbcHelper.withConnection(connection -> {
            for (Long paperId : paperIds) {
                exec(connection, "delete from notifications where related_type = 'PAPER' " +
                        "and related_id = " + paperId);
            }
            exec(connection, "delete from notifications where title like 'TEST_%'");
            exec(connection, "delete from papers where paper_no like '" + PAPER_PREFIX + "%'");
            exec(connection, "delete from users where email like '" + USER_PREFIX + "%'");
            return null;
        });
    }

    @Test
    void listFiltersPaginationAndOwnership() {
        jdbcHelper.inTransaction(connection -> {
            notificationService.notify(connection, authorId,
                    NotificationService.PAPER_SUBMITTED, "TEST_1", "c1", null, null);
            notificationService.notify(connection, authorId,
                    NotificationService.REVIEW_ASSIGNED, "TEST_2", "c2", null, null);
            notificationService.notify(connection, authorId,
                    NotificationService.DECISION, "TEST_3", "c3", null, null);
            notificationService.notify(connection, otherId,
                    NotificationService.PAPER_SUBMITTED, "TEST_other", "c4", null, null);
            return null;
        });

        long firstId = notificationService.list(authorId, false, 1, 1)
                .getItems().get(0).id();
        PageResponse<NotificationItem> page = notificationService.list(authorId, false, 1, 2);
        assertEquals(3, page.getTotal());
        assertEquals(2, page.getItems().size());
        assertEquals(3, notificationService.unreadCount(authorId));

        notificationService.markRead(authorId, firstId);
        assertEquals(2, notificationService.unreadCount(authorId));
        assertEquals(2, notificationService.list(authorId, true, 1, 20).getTotal());

        // 标记别人的通知：必须 404
        Long otherNotificationId = notificationService.list(otherId, false, 1, 1)
                .getItems().get(0).id();
        BusinessException error = assertThrows(BusinessException.class,
                () -> notificationService.markRead(authorId, otherNotificationId));
        assertEquals(404, error.getCode());

        notificationService.markAllRead(authorId);
        assertEquals(0, notificationService.unreadCount(authorId));
    }

    @Test
    void paperSubmitNotifiesAuthorAndAdmin() {
        long paperId = insertPaper("DRAFT", 3, true);
        paperService.submit(authorId, paperId);

        assertTrue(countNotifications(authorId, NotificationService.PAPER_SUBMITTED, paperId) >= 1);
        assertTrue(countNotifications(adminId, NotificationService.PAPER_SUBMITTED, paperId) >= 1);
    }

    @Test
    void failedSubmitWritesNoNotification() {
        long paperId = insertPaper("DRAFT", 2, true);

        assertThrows(BusinessException.class, () -> paperService.submit(authorId, paperId));
        assertEquals(0, countNotifications(authorId, NotificationService.PAPER_SUBMITTED, paperId));
        assertEquals(0, countNotifications(adminId, NotificationService.PAPER_SUBMITTED, paperId));
    }

    @Test
    void decisionNotifiesAuthor() {
        long paperId = insertPaper("REVIEW_RETURNED", 3, true);
        DecisionRequest request = new DecisionRequest();
        request.setDecision("ACCEPTED");
        adminPaperService.decide(adminId, paperId, request);

        assertTrue(countNotifications(authorId, NotificationService.DECISION, paperId) >= 1);
    }

    private long createUser(String tag) {
        String email = USER_PREFIX + tag + "_" + UUID.randomUUID() + "@example.com";
        return jdbcHelper.inTransaction(connection ->
                userDao.insert(connection, email, "not-a-real-hash"));
    }

    private void insertRole(java.sql.Connection connection, long userId, String role)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into user_roles (user_id, role) values (?, ?)")) {
            statement.setLong(1, userId);
            statement.setString(2, role);
            statement.executeUpdate();
        }
    }

    private long insertPaper(String status, int keywordCount, boolean withFile) {
        long paperId = jdbcHelper.inTransaction(connection -> {
            String sql = "insert into papers " +
                    "(paper_no, submitter_id, type_code, title_zh, title_en, " +
                    "abstract_zh, abstract_en, status) " +
                    "values (?, ?, 'RESEARCH', '测试标题', 'Test Title', " +
                    "'测试摘要', 'Test Abstract', ?)";
            try (PreparedStatement statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, PAPER_PREFIX
                        + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
                statement.setLong(2, authorId);
                statement.setString(3, status);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    assertTrue(keys.next());
                    return keys.getLong(1);
                }
            }
        });
        paperIds.add(paperId);

        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement author = connection.prepareStatement(
                    "insert into paper_authors " +
                            "(paper_id, seq_no, name, email, is_corresponding, corresponding_order) " +
                            "values (?, 1, '测试作者', ?, true, 1)")) {
                author.setLong(1, paperId);
                author.setString(2, "author_" + paperId + "@example.com");
                author.executeUpdate();
            }
            for (int i = 1; i <= keywordCount; i++) {
                try (PreparedStatement keyword = connection.prepareStatement(
                        "insert into paper_keywords " +
                                "(paper_id, seq_no, keyword_zh, keyword_en) values (?, ?, ?, ?)")) {
                    keyword.setLong(1, paperId);
                    keyword.setInt(2, i);
                    keyword.setString(3, "关键词" + i);
                    keyword.setString(4, "keyword" + i);
                    keyword.executeUpdate();
                }
            }
            if (withFile) {
                try (PreparedStatement file = connection.prepareStatement(
                        "insert into paper_files " +
                                "(paper_id, file_type, original_name, stored_path, size_bytes) " +
                                "values (?, 'MAIN', 'a.pdf', ?, 100)")) {
                    file.setLong(1, paperId);
                    file.setString(2, "papers/" + paperId + "/a.pdf");
                    file.executeUpdate();
                }
            }
            return null;
        });
        return paperId;
    }

    private long countNotifications(long userId, String type, long paperId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select count(*) from notifications " +
                            "where user_id = ? and type = ? and related_id = ?")) {
                statement.setLong(1, userId);
                statement.setString(2, type);
                statement.setLong(3, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getLong(1);
                }
            }
        });
    }

    private void exec(java.sql.Connection connection, String sql) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }
}
