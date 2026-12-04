package com.confhub.paper;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperFinalFileResponse;
import com.confhub.paper.dto.PaperSaveRequest;
import com.confhub.paper.service.PaperFileService;
import com.confhub.paper.service.PaperFinalFileService;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class PaperFinalFileServiceIntegrationTest {

    @Autowired
    private PaperFinalFileService paperFinalFileService;

    @Autowired
    private PaperService paperService;

    @Autowired
    private PaperFileService paperFileService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    private long authorId;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        authorId = createUser("paper_test_author_" + UUID.randomUUID() + "@example.com");
    }

    @AfterEach
    void cleanup() {
        for (Long paperId : paperIds) {
            try {
                paperFileService.deletePaperDirectory(paperId);
            } catch (RuntimeException ignored) {
                // 清理失败不影响测试结果
            }
        }
        jdbcHelper.withConnection(connection -> {
            try (PreparedStatement papers = connection.prepareStatement(
                    "delete from papers where submitter_id in " +
                            "(select id from users where email like 'paper_test_%')")) {
                papers.executeUpdate();
            }
            try (PreparedStatement mail = connection.prepareStatement(
                    "delete from mail_outbox where to_email like 'paper_test_%'")) {
                mail.executeUpdate();
            }
            try (PreparedStatement users = connection.prepareStatement(
                    "delete from users where email like 'paper_test_%'")) {
                users.executeUpdate();
            }
            return null;
        });
    }

    @Test
    void uploadFinalFileMarksFinalSubmittedAndDownloadable() throws Exception {
        long paperId = createAcceptedPaper();

        PaperFinalFileResponse response = paperFinalFileService.upload(
                authorId, paperId, pdf("final.pdf", "final-content"));
        assertEquals("final.pdf", response.getFileName());
        assertNotNull(response.getSubmittedAt());
        PaperDetailResponse detail = paperService.getDetail(authorId, paperId);
        assertEquals("FINAL_SUBMITTED", detail.getStatus());
        assertEquals("final.pdf", detail.getFinalFileName());
        assertNotNull(detail.getFinalSubmittedAt());

        PaperFinalFileService.Download download =
                paperFinalFileService.downloadForAuthor(authorId, paperId);
        assertEquals("final-content", new String(
                download.getResource().getInputStream().readAllBytes(), StandardCharsets.UTF_8));

        PaperFinalFileService.Download adminDownload =
                paperFinalFileService.downloadForAdmin(paperId);
        assertTrue(adminDownload.getResource().exists());
    }

    @Test
    void onlyAcceptedPaperCanUploadFinal() {
        long paperId = createSubmittedPaper();

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paperFinalFileService.upload(authorId, paperId, pdf("final.pdf", "x")));
        assertEquals(409, exception.getCode());
    }

    @Test
    void cannotUploadFinalTwice() {
        long paperId = createAcceptedPaper();
        paperFinalFileService.upload(authorId, paperId, pdf("final.pdf", "x"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paperFinalFileService.upload(authorId, paperId, pdf("final2.pdf", "y")));
        assertEquals(409, exception.getCode());
    }

    @Test
    void rejectsTooLargeAndBadExtension() {
        long paperId = createAcceptedPaper();

        MockMultipartFile tooLarge = new MockMultipartFile(
                "file", "final.pdf", "application/pdf", new byte[10 * 1024 * 1024 + 1]);
        BusinessException size = assertThrows(BusinessException.class,
                () -> paperFinalFileService.upload(authorId, paperId, tooLarge));
        assertEquals(400, size.getCode());

        BusinessException extension = assertThrows(BusinessException.class,
                () -> paperFinalFileService.upload(
                        authorId, paperId, pdf("final.exe", "x")));
        assertEquals(400, extension.getCode());
    }

    @Test
    void nonOwnerGets404() {
        long paperId = createAcceptedPaper();
        paperFinalFileService.upload(authorId, paperId, pdf("final.pdf", "x"));
        long otherId = createUser("paper_test_other_" + UUID.randomUUID() + "@example.com");

        BusinessException upload = assertThrows(BusinessException.class,
                () -> paperFinalFileService.upload(otherId, paperId, pdf("final.pdf", "x")));
        assertEquals(404, upload.getCode());

        BusinessException download = assertThrows(BusinessException.class,
                () -> paperFinalFileService.downloadForAuthor(otherId, paperId));
        assertEquals(404, download.getCode());
    }

    private long createSubmittedPaper() {
        PaperSaveRequest request = fullRequest();
        PaperDetailResponse detail = paperService.createDraft(authorId, request);
        long paperId = detail.getId();
        paperIds.add(paperId);
        paperFileService.upload(authorId, paperId, "MAIN", pdf("main.pdf", "main"));
        paperService.submit(authorId, paperId);
        return paperId;
    }

    private long createAcceptedPaper() {
        long paperId = createSubmittedPaper();
        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "update papers set status = 'ACCEPTED', decision = 'ACCEPTED', " +
                            "decided_by = ?, decided_at = current_timestamp " +
                            "where id = ? and status = 'SUBMITTED'")) {
                statement.setLong(1, authorId);
                statement.setLong(2, paperId);
                statement.executeUpdate();
            }
            return null;
        });
        return paperId;
    }

    private long createUser(String email) {
        return jdbcHelper.inTransaction(connection -> userDao.insert(connection, email, "test"));
    }

    private MockMultipartFile pdf(String name, String content) {
        return new MockMultipartFile(
                "file", name, "application/pdf", content.getBytes(StandardCharsets.UTF_8));
    }

    private PaperSaveRequest fullRequest() {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setTitleZh("定稿测试");
        request.setTitleEn("Final File Test");
        request.setAbstractZh("中文摘要");
        request.setAbstractEn("English abstract");

        PaperSaveRequest.Author author = new PaperSaveRequest.Author();
        author.setName("张三");
        author.setNamePinyin("Zhang San");
        author.setEmail("zhangsan@example.com");
        author.setCoFirst(true);
        author.setCorresponding(true);
        author.setCorrespondingOrder(1);
        PaperSaveRequest.Affiliation affiliation = new PaperSaveRequest.Affiliation();
        affiliation.setAffiliationName("某大学计算机学院");
        affiliation.setPostalCode("510000");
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
}
