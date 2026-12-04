package com.confhub.admin.registration;

import com.confhub.admin.registration.service.AdminRegistrationService;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.PreparedStatement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AdminRegistrationServiceIntegrationTest {

    @Autowired
    private AdminRegistrationService adminRegistrationService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @BeforeEach
    void setUp() {
        insertRegistration("TEST_ADMIN_报名一", "STUDENT");
        insertRegistration("TEST_ADMIN_报名二", "AUTHOR");
    }

    @AfterEach
    void cleanup() {
        jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "delete from attendee_registrations where email like 'public_test_admin_%'")) {
                statement.executeUpdate();
            }
            return null;
        });
    }

    @Test
    void listFiltersAndPaginates() {
        var all = adminRegistrationService.list(null, null, 1, 20);
        assertTrue(all.getTotal() >= 2);

        var students = adminRegistrationService.list(null, "STUDENT", 1, 20);
        assertTrue(students.getItems().stream()
                .allMatch(item -> item.attendeeType().equals("STUDENT")));

        var searched = adminRegistrationService.list("TEST_ADMIN_报名一", null, 1, 20);
        assertEquals(1, searched.getTotal());

        assertThrows(BusinessException.class,
                () -> adminRegistrationService.list(null, null, 0, 20));
    }

    @Test
    void csvContainsBomHeaderAndChineseLabels() {
        var items = adminRegistrationService.export("public_test_admin_", null);
        String csv = adminRegistrationService.toCsv(items);

        assertTrue(csv.startsWith("﻿"));
        assertTrue(csv.contains("姓名,邮箱,电话,工作单位,邮编,类型,备注,报名时间"));
        assertTrue(csv.contains("学生"));
        assertTrue(csv.contains("作者"));
        assertTrue(csv.contains("TEST_ADMIN_报名一"));
    }

    private void insertRegistration(String name, String type) {
        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "insert into attendee_registrations " +
                            "(name, email, phone, work_unit, postal_code, attendee_type, remark) " +
                            "values (?, ?, '13800000000', 'TEST大学', '510000', ?, 'TEST备注')")) {
                statement.setString(1, name);
                statement.setString(2, "public_test_admin_" + UUID.randomUUID() + "@example.com");
                statement.setString(3, type);
                statement.executeUpdate();
            }
            return null;
        });
    }
}
