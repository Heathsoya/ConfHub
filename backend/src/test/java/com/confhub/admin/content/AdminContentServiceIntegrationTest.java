package com.confhub.admin.content;

import com.confhub.admin.content.dto.ConferenceUpdateRequest;
import com.confhub.admin.content.dto.DateRequest;
import com.confhub.admin.content.dto.ScheduleRequest;
import com.confhub.admin.content.dto.TopicRequest;
import com.confhub.admin.content.service.AdminContentService;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.portal.service.PublicContentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.PreparedStatement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AdminContentServiceIntegrationTest {

    @Autowired
    private AdminContentService adminContentService;

    @Autowired
    private PublicContentService publicContentService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @AfterEach
    void cleanup() {
        jdbcHelper.withConnection(connection -> {
            deleteLike(connection, "delete from schedule_items where title like 'TEST_ADMIN_%'");
            deleteLike(connection, "delete from topics where name like 'TEST_ADMIN_%'");
            deleteLike(connection, "delete from important_dates where code like 'TEST_ADMIN_%'");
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
    void conferenceUpdateIsVisiblePublicly() {
        ConferenceUpdateRequest request = new ConferenceUpdateRequest(
                "TEST_ADMIN_会议", "TEST_ADMIN_介绍", "TEST_ADMIN_写作要求",
                "TEST_ADMIN_地点", "admin@example.com", "12345678");
        adminContentService.updateConference(request);

        assertEquals("TEST_ADMIN_会议", adminContentService.getConference().name());
        assertEquals("TEST_ADMIN_写作要求",
                publicContentService.cfp().conference().cfpText());
    }

    @Test
    void dateCrudWorks() {
        DateRequest create = new DateRequest(
                "TEST_ADMIN_DATE", "TEST_ADMIN_日期",
                "2026-12-01 09:00:00", "2026-12-02 18:00:00", 10);
        adminContentService.createDate(create);
        var created = adminContentService.listDates().stream()
                .filter(item -> item.code().equals("TEST_ADMIN_DATE"))
                .findFirst()
                .orElseThrow();
        assertNotNull(created.startAt());

        DateRequest update = new DateRequest(
                "TEST_ADMIN_DATE", "TEST_ADMIN_日期修改",
                "2026-12-03 09:00:00", "2026-12-04 18:00:00", 11);
        adminContentService.updateDate(created.id(), update);
        assertTrue(adminContentService.listDates().stream()
                .anyMatch(item -> item.title().equals("TEST_ADMIN_日期修改")));

        adminContentService.deleteDate(created.id());
        assertTrue(adminContentService.listDates().stream()
                .noneMatch(item -> item.code().equals("TEST_ADMIN_DATE")));
        assertThrows(BusinessException.class,
                () -> adminContentService.deleteDate(created.id()));
    }

    @Test
    void dateRejectsReversedPeriod() {
        DateRequest request = new DateRequest(
                "TEST_ADMIN_BAD", "TEST_ADMIN_错误",
                "2026-12-02 09:00:00", "2026-12-01 09:00:00", 0);
        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminContentService.createDate(request));
        assertEquals(400, exception.getCode());
    }

    @Test
    void topicCrudWorks() {
        adminContentService.createTopic(new TopicRequest(
                "TEST_ADMIN_专题", "TEST_ADMIN_专题简介", 3, 1));
        var topic = adminContentService.listTopics().stream()
                .filter(item -> item.name().equals("TEST_ADMIN_专题"))
                .findFirst()
                .orElseThrow();
        assertEquals(3, topic.reportCount());

        adminContentService.updateTopic(topic.id(), new TopicRequest(
                "TEST_ADMIN_专题修改", "TEST_ADMIN_专题简介2", 4, 2));
        assertTrue(adminContentService.listTopics().stream()
                .anyMatch(item -> item.name().equals("TEST_ADMIN_专题修改")));

        adminContentService.deleteTopic(topic.id());
        assertTrue(adminContentService.listTopics().stream()
                .noneMatch(item -> item.name().equals("TEST_ADMIN_专题修改")));
    }

    @Test
    void scheduleCrudWorks() {
        ScheduleRequest create = new ScheduleRequest(
                "2026-12-15", "09:00", "10:00", "TEST_ADMIN_日程",
                "SESSION", "TEST_ADMIN_报告厅", "TEST_ADMIN_说明", 1);
        adminContentService.createSchedule(create);
        var item = adminContentService.listSchedule().stream()
                .filter(row -> row.title().equals("TEST_ADMIN_日程"))
                .findFirst()
                .orElseThrow();
        assertEquals("09:00", item.startTime());

        ScheduleRequest update = new ScheduleRequest(
                "2026-12-16", "10:00", "11:00", "TEST_ADMIN_日程修改",
                "OTHER", "TEST_ADMIN_地点", "TEST_ADMIN_说明2", 2);
        adminContentService.updateSchedule(item.id(), update);
        assertTrue(adminContentService.listSchedule().stream()
                .anyMatch(row -> row.title().equals("TEST_ADMIN_日程修改")));

        adminContentService.deleteSchedule(item.id());
        assertTrue(adminContentService.listSchedule().stream()
                .noneMatch(row -> row.title().equals("TEST_ADMIN_日程修改")));
    }

    @Test
    void scheduleRejectsInvalidType() {
        ScheduleRequest request = new ScheduleRequest(
                "2026-12-15", "09:00", "10:00", "TEST_ADMIN_错误日程",
                "BAD", null, null, 0);
        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminContentService.createSchedule(request));
        assertEquals(400, exception.getCode());
    }

    private void deleteLike(java.sql.Connection connection, String sql) throws java.sql.SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }
}
