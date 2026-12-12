package com.confhub.admin.content;

import com.confhub.admin.content.dto.TopicRequest;
import com.confhub.admin.content.service.AdminContentFileService;
import com.confhub.admin.content.service.AdminContentService;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.content.storage.ContentFileStorage;
import com.confhub.portal.service.PublicContentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AdminContentFileServiceIntegrationTest {

    @Autowired
    private AdminContentFileService adminContentFileService;

    @Autowired
    private AdminContentService adminContentService;

    @Autowired
    private PublicContentService publicContentService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private ContentFileStorage contentFileStorage;

    @AfterEach
    void cleanup() {
        jdbcHelper.withConnection(connection -> {
            deleteFiles(connection, "select ppt_path from reports where title like 'TEST_FILE_%'");
            deleteFiles(connection, "select stored_path from materials where title like 'TEST_FILE_%'");
            deleteFiles(connection, "select pdf_path from notices where title like 'TEST_FILE_%'");
            deleteFiles(connection, "select logo_path from organizers where name like 'TEST_FILE_%'");
            deleteFiles(connection, "select photo_path from experts where name like 'TEST_FILE_%'");
            deleteLike(connection, "delete from reports where title like 'TEST_FILE_%'");
            deleteLike(connection, "delete from materials where title like 'TEST_FILE_%'");
            deleteLike(connection, "delete from notices where title like 'TEST_FILE_%'");
            deleteLike(connection, "delete from organizers where name like 'TEST_FILE_%'");
            deleteLike(connection, "delete from experts where name like 'TEST_FILE_%'");
            deleteLike(connection, "delete from topics where name like 'TEST_FILE_%'");
            return null;
        });
    }

    @Test
    void organizerLogoCanBeUploadedReplacedAndDeleted() throws Exception {
        adminContentFileService.createOrganizer("TEST_FILE_主办", "HOST",
                "https://example.com", 1, jpg("logo.jpg", "logo1"));
        var organizer = adminContentFileService.organizers().stream()
                .filter(item -> item.name().equals("TEST_FILE_主办"))
                .findFirst()
                .orElseThrow();
        assertEquals("logo1", read(publicContentService.organizerLogo(organizer.id())));

        adminContentFileService.updateOrganizer(organizer.id(), "TEST_FILE_主办修改",
                "CO_ORGANIZER", "https://example.org", 2, jpg("logo2.png", "logo2"));
        var updated = adminContentFileService.organizers().stream()
                .filter(item -> item.id() == organizer.id())
                .findFirst()
                .orElseThrow();
        assertEquals("TEST_FILE_主办修改", updated.name());
        assertEquals("logo2", read(publicContentService.organizerLogo(organizer.id())));

        adminContentFileService.deleteOrganizer(organizer.id());
        BusinessException missing = assertThrows(BusinessException.class,
                () -> publicContentService.organizerLogo(organizer.id()));
        assertEquals(404, missing.getCode());
    }

    @Test
    void noticePdfAndMaterialFileLifecycle() throws Exception {
        adminContentFileService.createNotice("TEST_FILE_通知", "通知内容", "TEST发布单位",
                true, null, null, pdf("notice.pdf", "notice"));
        var notice = adminContentFileService.notices().stream()
                .filter(item -> item.title().equals("TEST_FILE_通知"))
                .findFirst()
                .orElseThrow();
        assertEquals("notice", read(publicContentService.noticePdf(notice.id())));
        assertTrue(publicContentService.notices().stream()
                .anyMatch(item -> item.id() == notice.id()));

        adminContentFileService.createMaterial("TEST_FILE_资料", "资料说明", 1,
                pdf("material.pdf", "material"));
        var material = adminContentFileService.materials().stream()
                .filter(item -> item.title().equals("TEST_FILE_资料"))
                .findFirst()
                .orElseThrow();
        assertEquals("material", read(publicContentService.materialFile(material.id())));

        adminContentFileService.updateMaterial(material.id(), "TEST_FILE_资料修改",
                "资料说明2", 2, pdf("material2.pdf", "material2"));
        assertEquals("material2", read(publicContentService.materialFile(material.id())));

        adminContentFileService.deleteMaterial(material.id());
        BusinessException materialMissing = assertThrows(BusinessException.class,
                () -> publicContentService.materialFile(material.id()));
        assertEquals(404, materialMissing.getCode());

        adminContentFileService.deleteNotice(notice.id());
        BusinessException noticeMissing = assertThrows(BusinessException.class,
                () -> publicContentService.noticePdf(notice.id()));
        assertEquals(404, noticeMissing.getCode());
    }

    @Test
    void reportPptAndExpertPhotoAndReferenceProtection() throws Exception {
        adminContentService.createTopic(new TopicRequest("TEST_FILE_专题", "专题简介", 0, 1));
        long topicId = adminContentService.listTopics().stream()
                .filter(item -> item.name().equals("TEST_FILE_专题"))
                .findFirst()
                .orElseThrow()
                .id();

        adminContentFileService.createExpert("KEYNOTE", "TEST_FILE_专家", "MALE",
                "TEST大学", null, null, null, "专家简介", 1,
                jpg("photo.jpg", "photo"));
        long expertId = adminContentFileService.experts().stream()
                .filter(item -> item.name().equals("TEST_FILE_专家"))
                .findFirst()
                .orElseThrow()
                .id();
        assertEquals("photo", read(publicContentService.expertPhoto(expertId)));

        adminContentFileService.createReport(topicId, expertId, "TEST_FILE_报告",
                "报告摘要", "KEYNOTE", null, null, "TEST报告厅", 1,
                pdf("report.pdf", "ppt"));
        var report = adminContentFileService.reports().stream()
                .filter(item -> item.title().equals("TEST_FILE_报告"))
                .findFirst()
                .orElseThrow();
        assertEquals("ppt", read(publicContentService.reportPpt(report.id())));

        BusinessException referenced = assertThrows(BusinessException.class,
                () -> adminContentFileService.deleteExpert(expertId));
        assertEquals(409, referenced.getCode());

        adminContentFileService.deleteReport(report.id());
        adminContentFileService.deleteExpert(expertId);
        assertTrue(adminContentFileService.experts().stream()
                .noneMatch(item -> item.id() == expertId));
    }

    @Test
    void invalidFilesAreRejected() {
        BusinessException material = assertThrows(BusinessException.class,
                () -> adminContentFileService.createMaterial("TEST_FILE_坏资料", null, 1,
                        plain("bad.exe", "x")));
        assertEquals(400, material.getCode());

        BusinessException expert = assertThrows(BusinessException.class,
                () -> adminContentFileService.createExpert("KEYNOTE", "TEST_FILE_坏专家",
                        null, null, null, null, null, null, 1,
                        pdf("bad.pdf", "x")));
        assertEquals(400, expert.getCode());
    }

    private String read(PublicContentService.PublicFile file) throws Exception {
        return new String(file.resource().getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    private MockMultipartFile jpg(String name, String content) {
        return new MockMultipartFile("file", name, "image/jpeg",
                content.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile pdf(String name, String content) {
        return new MockMultipartFile("file", name, "application/pdf",
                content.getBytes(StandardCharsets.UTF_8));
    }

    private MockMultipartFile plain(String name, String content) {
        return new MockMultipartFile("file", name, "application/octet-stream",
                content.getBytes(StandardCharsets.UTF_8));
    }

    private void deleteFiles(java.sql.Connection connection, String sql) throws java.sql.SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                contentFileStorage.delete(resultSet.getString(1));
            }
        }
    }

    private void deleteLike(java.sql.Connection connection, String sql)
            throws java.sql.SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }
}
