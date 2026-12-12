package com.confhub.portal;

import com.confhub.content.storage.ContentFileStorage;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.portal.dto.CfpResponse;
import com.confhub.portal.dto.HomeResponse;
import com.confhub.portal.dto.RegistrationRequest;
import com.confhub.portal.dto.RegistrationResponse;
import com.confhub.portal.service.PublicContentService;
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
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class PublicContentServiceIntegrationTest {

    @Autowired
    private PublicContentService publicContentService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private ContentFileStorage contentFileStorage;

    private long materialId;
    private long topicId;
    private long expertId;
    private String materialPath;

    @BeforeEach
    void setUp() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "TEST资料.pdf", "application/pdf", "material".getBytes(StandardCharsets.UTF_8));
        materialPath = contentFileStorage.store("materials", file, "pdf");
        long materialSize = file.getSize();

        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement conference = connection.prepareStatement(
                    "update conference_info set name='TEST会议', introduction='TEST介绍', " +
                            "cfp_text='TEST写作要求', venue='TEST场地', " +
                            "contact_email='test@example.com' where id=1")) {
                conference.executeUpdate();
            }
            insertOrganizer(connection, "TEST主办", "HOST");
            insertOrganizer(connection, "TEST协办", "CO_ORGANIZER");
            insertDate(connection, "TEST_DATE");
            insertNotice(connection, "TEST紧急有效", true, null);
            insertNotice(connection, "TEST普通有效", false, null);
            insertNotice(connection, "TEST紧急过期", null, "current_timestamp - interval '1 day'");

            topicId = insertTopic(connection, "TEST专题");
            expertId = insertExpert(connection, "TEST报告专家");
            insertReport(connection, expertId, topicId, "TEST报告");
            insertSchedule(connection);
            materialId = insertMaterial(connection, materialPath, materialSize);
            return null;
        });
    }

    @AfterEach
    void cleanup() {
        if (materialPath != null) {
            contentFileStorage.delete(materialPath);
        }
        jdbcHelper.withConnection(connection -> {
            deleteLike(connection, "delete from attendee_registrations where email like 'public_test_%'");
            deleteLike(connection, "delete from reports where title like 'TEST_%'");
            deleteLike(connection, "delete from schedule_items where title like 'TEST_%'");
            deleteLike(connection, "delete from materials where title like 'TEST_%'");
            deleteLike(connection, "delete from notices where title like 'TEST_%'");
            deleteLike(connection, "delete from important_dates where code like 'TEST_%'");
            deleteLike(connection, "delete from organizers where name like 'TEST_%'");
            deleteLike(connection, "delete from topics where name like 'TEST_%'");
            deleteLike(connection, "delete from experts where name like 'TEST_%'");
            try (PreparedStatement restore = connection.prepareStatement(
                    "update conference_info set name='ConfHub 学术会议', " +
                            "introduction='会议简介待完善。', cfp_text=null, venue='待定', " +
                            "contact_email='confhub@example.com', contact_phone=null where id=1")) {
                restore.executeUpdate();
            }
            return null;
        });
    }

    @Test
    void homeContainsConferenceOrganizersDatesAndUrgentValidNotices() {
        HomeResponse home = publicContentService.home();
        assertNotNull(home.conference());
        assertEquals("TEST会议", home.conference().name());
        assertEquals("TEST写作要求", home.conference().cfpText());
        assertEquals(2, home.organizers().size());
        assertTrue(home.importantDates().stream().anyMatch(item -> item.code().equals("TEST_DATE")));
        assertTrue(home.urgentNotices().stream()
                .anyMatch(item -> item.title().equals("TEST紧急有效")));
        assertTrue(home.urgentNotices().stream()
                .noneMatch(item -> item.title().equals("TEST普通有效")));
        assertTrue(home.urgentNotices().stream()
                .noneMatch(item -> item.title().equals("TEST紧急过期")));
    }

    @Test
    void cfpContainsTopicsWithReportCountAndMaterials() {
        CfpResponse cfp = publicContentService.cfp();
        assertEquals("TEST写作要求", cfp.conference().cfpText());
        assertTrue(cfp.topics().stream()
                .anyMatch(item -> item.id() == topicId && item.reportCount() == 1));
        assertTrue(cfp.materials().stream()
                .anyMatch(item -> item.id() == materialId
                        && item.downloadUrl().endsWith("/file")));
    }

    @Test
    void noticesFilterValidity() {
        var notices = publicContentService.notices();
        assertTrue(notices.stream().anyMatch(item -> item.title().equals("TEST紧急有效")));
        assertTrue(notices.stream().anyMatch(item -> item.title().equals("TEST普通有效")));
        assertTrue(notices.stream().noneMatch(item -> item.title().equals("TEST紧急过期")));
    }

    @Test
    void expertsReportsAndScheduleAreReadable() {
        assertTrue(publicContentService.experts("KEYNOTE").stream()
                .anyMatch(item -> item.id() == expertId && item.expertType().equals("KEYNOTE")));
        assertTrue(publicContentService.reports().stream()
                .anyMatch(item -> item.title().equals("TEST报告")
                        && item.expertName().equals("TEST报告专家")
                        && item.topicName().equals("TEST专题")));
        assertTrue(publicContentService.schedule().stream()
                .anyMatch(item -> item.title().equals("TEST日程")));
    }

    @Test
    void registrationCreatesAndRejectsDuplicateAndInvalidType() {
        RegistrationRequest request = new RegistrationRequest(
                "测试参会人", "Public_Test_" + UUID.randomUUID() + "@example.com",
                "13800000000", "TEST大学", "510000", "STUDENT", "测试备注");
        RegistrationResponse response = publicContentService.register(request);
        assertNotNull(response.createdAt());
        assertEquals(request.email().toLowerCase(), response.email());

        BusinessException duplicate = assertThrows(BusinessException.class,
                () -> publicContentService.register(request));
        assertEquals(409, duplicate.getCode());

        RegistrationRequest invalidType = new RegistrationRequest(
                "测试", "public_test_bad_" + UUID.randomUUID() + "@example.com",
                null, null, null, "BAD", null);
        BusinessException bad = assertThrows(BusinessException.class,
                () -> publicContentService.register(invalidType));
        assertEquals(400, bad.getCode());

        RegistrationRequest blank = new RegistrationRequest(
                " ", "public_test_blank_" + UUID.randomUUID() + "@example.com",
                null, null, null, null, null);
        BusinessException empty = assertThrows(BusinessException.class,
                () -> publicContentService.register(blank));
        assertEquals(400, empty.getCode());
    }

    @Test
    void materialFileCanBeLoaded() throws Exception {
        PublicContentService.PublicFile file = publicContentService.materialFile(materialId);
        assertTrue(file.resource().exists());
        assertEquals("material", new String(
                file.resource().getInputStream().readAllBytes(), StandardCharsets.UTF_8));
    }

    private void insertOrganizer(java.sql.Connection connection, String name, String type)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into organizers (name, organizer_type, display_order) values (?, ?, 1)")) {
            statement.setString(1, name);
            statement.setString(2, type);
            statement.executeUpdate();
        }
    }

    private void insertDate(java.sql.Connection connection, String code) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into important_dates (code, title, display_order) values (?, 'TEST日期', 1)")) {
            statement.setString(1, code);
            statement.executeUpdate();
        }
    }

    private void insertNotice(java.sql.Connection connection,
                              String title,
                              Boolean urgent,
                              String validUntilExpression) throws SQLException {
        String validUntil = validUntilExpression == null
                ? "current_timestamp + interval '1 day'" : validUntilExpression;
        String sql = "insert into notices (title, content, is_urgent, valid_from, valid_until) " +
                "values (?, 'TEST内容', ?, current_timestamp - interval '1 day', "
                + validUntil + ")";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            statement.setBoolean(2, Boolean.TRUE.equals(urgent));
            statement.executeUpdate();
        }
    }

    private long insertTopic(java.sql.Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into topics (name, description, report_count, display_order) " +
                        "values (?, 'TEST专题简介', 1, 1)",
                Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.executeUpdate();
            return key(statement);
        }
    }

    private long insertExpert(java.sql.Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into experts (expert_type, name, work_unit, bio, display_order) " +
                        "values ('KEYNOTE', ?, 'TEST大学', 'TEST简介', 1)",
                Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, name);
            statement.executeUpdate();
            return key(statement);
        }
    }

    private void insertReport(java.sql.Connection connection,
                              long expertId,
                              long topicId,
                              String title) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into reports (topic_id, expert_id, title, summary, report_type, " +
                        "start_at, end_at, location, display_order) " +
                        "values (?, ?, ?, 'TEST摘要', 'KEYNOTE', current_timestamp, " +
                        "current_timestamp + interval '1 hour', 'TEST报告厅', 1)")) {
            statement.setLong(1, topicId);
            statement.setLong(2, expertId);
            statement.setString(3, title);
            statement.executeUpdate();
        }
    }

    private void insertSchedule(java.sql.Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into schedule_items (item_date, start_time, end_time, title, item_type, " +
                        "location, description, display_order) " +
                        "values (current_date, time '09:00', time '10:00', 'TEST日程', " +
                        "'SESSION', 'TEST报告厅', 'TEST说明', 1)")) {
            statement.executeUpdate();
        }
    }

    private long insertMaterial(java.sql.Connection connection,
                                String path,
                                long size) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "insert into materials (title, description, file_name, stored_path, file_size, " +
                        "display_order) values ('TEST资料', 'TEST资料说明', 'TEST资料.pdf', ?, ?, 1)",
                Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, path);
            statement.setLong(2, size);
            statement.executeUpdate();
            return key(statement);
        }
    }

    private long key(Statement statement) throws SQLException {
        try (ResultSet keys = statement.getGeneratedKeys()) {
            keys.next();
            return keys.getLong(1);
        }
    }

    private void deleteLike(java.sql.Connection connection, String sql) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }
}
