package com.confhub.paper;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class PaperFileServiceIntegrationTest {

    @Autowired
    private PaperService paperService;

    @Autowired
    private PaperFileService paperFileService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    private long userId;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        userId = createUser("paper_test_" + UUID.randomUUID() + "@example.com");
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
    void uploadMainAndDownload() throws Exception {
        long paperId = createDraft(fullRequest());
        PaperDetailResponse.File file = paperFileService.upload(
                userId, paperId, "MAIN", pdf("main.pdf", "hello"));

        assertEquals("MAIN", file.getFileType());
        PaperFileService.Download download = paperFileService.download(userId, paperId, file.getId());
        String content = new String(
                download.getResource().getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertEquals("hello", content);
        assertEquals(1, paperService.getDetail(userId, paperId).getFiles().size());
    }

    @Test
    void replaceMainKeepsOnlyOneMainFile() {
        long paperId = createDraft(fullRequest());
        paperFileService.upload(userId, paperId, "MAIN", pdf("first.pdf", "first"));
        paperFileService.upload(userId, paperId, "MAIN", pdf("second.pdf", "second"));

        List<PaperDetailResponse.File> files = paperService.getDetail(userId, paperId).getFiles();
        long mainCount = files.stream().filter(file -> "MAIN".equals(file.getFileType())).count();
        assertEquals(1, mainCount);
        assertEquals("second.pdf",
                files.stream().filter(file -> "MAIN".equals(file.getFileType())).findFirst()
                        .orElseThrow().getOriginalName());
    }

    @Test
    void supplementUploadAndDelete() {
        long paperId = createDraft(fullRequest());
        paperFileService.upload(userId, paperId, "MAIN", pdf("main.pdf", "main"));
        PaperDetailResponse.File supplement = paperFileService.upload(
                userId, paperId, "SUPPLEMENT", pdf("appendix.pdf", "appendix"));

        assertEquals(2, paperService.getDetail(userId, paperId).getFiles().size());

        paperFileService.delete(userId, paperId, supplement.getId());
        assertEquals(1, paperService.getDetail(userId, paperId).getFiles().size());
    }

    @Test
    void rejectsTooLargeAndBadExtension() {
        long paperId = createDraft(fullRequest());

        MockMultipartFile tooLarge = new MockMultipartFile(
                "file", "big.pdf", "application/pdf", new byte[10 * 1024 * 1024 + 1]);
        BusinessException sizeException = assertThrows(BusinessException.class,
                () -> paperFileService.upload(userId, paperId, "MAIN", tooLarge));
        assertEquals(400, sizeException.getCode());
        assertTrue(sizeException.getMessage().contains("10MB"));

        MockMultipartFile badExtension = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "x".getBytes(StandardCharsets.UTF_8));
        BusinessException extensionException = assertThrows(BusinessException.class,
                () -> paperFileService.upload(userId, paperId, "MAIN", badExtension));
        assertEquals(400, extensionException.getCode());
        assertTrue(extensionException.getMessage().contains("不支持"));
    }

    @Test
    void nonOwnerGets404() {
        long paperId = createDraft(fullRequest());
        long otherUserId = createUser("paper_test_other_" + UUID.randomUUID() + "@example.com");
        PaperDetailResponse.File file = paperFileService.upload(
                userId, paperId, "MAIN", pdf("main.pdf", "main"));

        BusinessException upload = assertThrows(BusinessException.class,
                () -> paperFileService.upload(otherUserId, paperId, "SUPPLEMENT", pdf("x.pdf", "x")));
        assertEquals(404, upload.getCode());

        BusinessException download = assertThrows(BusinessException.class,
                () -> paperFileService.download(otherUserId, paperId, file.getId()));
        assertEquals(404, download.getCode());

        BusinessException delete = assertThrows(BusinessException.class,
                () -> paperFileService.delete(otherUserId, paperId, file.getId()));
        assertEquals(404, delete.getCode());
    }

    @Test
    void submittedPaperIsReadOnlyForFiles() {
        long paperId = createDraft(fullRequest());
        PaperDetailResponse.File main = paperFileService.upload(
                userId, paperId, "MAIN", pdf("main.pdf", "main"));
        paperService.submit(userId, paperId);

        BusinessException upload = assertThrows(BusinessException.class,
                () -> paperFileService.upload(
                        userId, paperId, "SUPPLEMENT", pdf("appendix.pdf", "appendix")));
        assertEquals(409, upload.getCode());

        BusinessException delete = assertThrows(BusinessException.class,
                () -> paperFileService.delete(userId, paperId, main.getId()));
        assertEquals(409, delete.getCode());
    }

    private long createDraft(PaperSaveRequest request) {
        PaperDetailResponse detail = paperService.createDraft(userId, request);
        paperIds.add(detail.getId());
        return detail.getId();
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
        request.setTitleZh("文件测试");
        request.setTitleEn("File Test");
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
