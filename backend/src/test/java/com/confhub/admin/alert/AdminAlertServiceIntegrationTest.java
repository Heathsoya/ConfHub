package com.confhub.admin.alert;

import com.confhub.admin.alert.dto.AdminAlertItem;
import com.confhub.admin.alert.service.AdminAlertService;
import com.confhub.common.api.PageResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class AdminAlertServiceIntegrationTest {

    @Autowired
    private AdminAlertService adminAlertService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @AfterEach
    void cleanup() {
        jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "delete from admin_alerts where title like 'TEST_ALERT_%'")) {
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Test
    void listUnreadAndMarkRead() {
        long unreadId = insertAlert("TEST_ALERT_UNREAD_" + UUID.randomUUID(), false);
        insertAlert("TEST_ALERT_READ_" + UUID.randomUUID(), true);

        PageResponse<AdminAlertItem> unread = adminAlertService.list(true, 1, 20);
        assertEquals(1, unread.getTotal());

        PageResponse<AdminAlertItem> all = adminAlertService.list(false, 1, 20);
        assertEquals(2, all.getTotal());

        adminAlertService.markRead(unreadId);
        assertEquals(0, adminAlertService.list(true, 1, 20).getTotal());
    }

    @Test
    void markReadMissingReturns404() {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminAlertService.markRead(99999999L));
        assertEquals(404, exception.getCode());
    }

    private long insertAlert(String title, boolean read) {
        return jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "insert into admin_alerts (alert_type, title, content, is_read) " +
                            "values ('TEST', ?, 'test content', ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                statement.setString(1, title);
                statement.setBoolean(2, read);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    keys.next();
                    return keys.getLong(1);
                }
            }
        });
    }
}
