package com.confhub.paper;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.db.SqlErrors;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.exception.DataAccessException;
import com.confhub.paper.dao.PaperDao;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperListItemResponse;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class PaperServiceIntegrationTest {

    @Autowired
    private PaperService paperService;

    @Autowired
    private PaperFileService paperFileService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    @Autowired
    private PaperDao paperDao;

    private long userId;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        userId = createUser("paper_test_" + UUID.randomUUID() + "@example.com");
    }

    @AfterEach
    void cleanup() {
        // 测试上传的文件目录不走 SQL 清理，先按 paperId 删目录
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
    void createDraftPersistsFullDataAndListAbstract() {
        long paperId = createDraft(fullRequest("数据库系统测试", "Database System Test"));

        PaperDetailResponse detail = paperService.getDetail(userId, paperId);
        assertNotNull(detail.getPaperNo());
        assertTrue(detail.getPaperNo().matches("CF-\\d{4}-[A-Z0-9]{6}"));
        assertEquals("DRAFT", detail.getStatus());
        assertEquals(1, detail.getAuthors().size());
        assertEquals(1, detail.getAuthors().get(0).getAffiliations().size());
        assertTrue(detail.getAuthors().get(0).isCoFirst());
        assertTrue(detail.getAuthors().get(0).isCorresponding());
        assertEquals(3, detail.getKeywords().size());

        List<PaperListItemResponse> items = paperService.list(userId, null, null);
        assertEquals(1, items.size());
        assertEquals("中文摘要", items.get(0).getAbstractZh());
        assertEquals(3L, items.get(0).getKeywordCount());
        assertTrue(items.get(0).getAuthorNames().contains("张三"));
    }

    @Test
    void draftAllowsEmptyTitlesAndAbstracts() {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setAuthors(List.of());
        request.setKeywords(List.of());

        long paperId = createDraft(request);
        PaperDetailResponse detail = paperService.getDetail(userId, paperId);
        assertNull(detail.getTitleZh());
        assertNull(detail.getAbstractZh());
        assertEquals("DRAFT", detail.getStatus());

        List<PaperListItemResponse> items = paperService.list(userId, null, null);
        assertNull(items.get(0).getAbstractZh());
        assertEquals(0L, items.get(0).getKeywordCount());
    }

    @Test
    void updateDraftReplacesAuthorsKeywordsAndKeepsFiles() {
        long paperId = createDraft(fullRequest("旧标题", "Old Title"));
        paperFileService.upload(userId, paperId, "MAIN", pdf("main.pdf"));

        PaperSaveRequest update = fullRequest("新标题", "New Title");
        update.setAuthors(List.of(
                author("李四", "lisi@example.com", false, null, false),
                author("王五", "wangwu@example.com", false, null, false)
        ));
        update.setKeywords(List.of(keyword("测试", "Test"), keyword("更新", "Update")));

        PaperDetailResponse detail = paperService.updateDraft(userId, paperId, update);
        assertEquals("新标题", detail.getTitleZh());
        assertEquals(2, detail.getAuthors().size());
        assertEquals("李四", detail.getAuthors().get(0).getName());
        assertEquals(2, detail.getKeywords().size());
        assertEquals(1, detail.getFiles().size());
    }

    @Test
    void submitRequiresMainFile() {
        long paperId = createDraft(fullRequest("无正文", "No Main File"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paperService.submit(userId, paperId));
        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("正文"));
    }

    @Test
    void submitRequiresThreeKeywords() {
        PaperSaveRequest request = fullRequest("两关键词", "Two Keywords");
        request.setKeywords(List.of(keyword("数据库", "Database"), keyword("事务", "Transaction")));
        long paperId = createDraft(request);
        paperFileService.upload(userId, paperId, "MAIN", pdf("main.pdf"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paperService.submit(userId, paperId));
        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("3-5"));
    }

    @Test
    void submitRequiresBothKeywordLanguages() {
        PaperSaveRequest request = fullRequest("关键词不完整", "Incomplete Keywords");
        request.setKeywords(List.of(
                keyword("数据库", "Database"),
                keyword("事务", "Transaction"),
                keyword("索引", null)
        ));
        long paperId = createDraft(request);
        paperFileService.upload(userId, paperId, "MAIN", pdf("main.pdf"));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paperService.submit(userId, paperId));
        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("中英文"));
    }

    @Test
    void fullSubmitMarksSubmittedAndLocksEditing() {
        long paperId = createDraft(fullRequest("完整提交", "Full Submit"));
        paperFileService.upload(userId, paperId, "MAIN", pdf("main.pdf"));

        PaperDetailResponse submitted = paperService.submit(userId, paperId);
        assertEquals("SUBMITTED", submitted.getStatus());
        assertNotNull(submitted.getSubmittedAt());

        BusinessException update = assertThrows(BusinessException.class,
                () -> paperService.updateDraft(userId, paperId, fullRequest("改标题", "Change Title")));
        assertEquals(409, update.getCode());

        BusinessException delete = assertThrows(BusinessException.class,
                () -> paperService.deleteDraft(userId, paperId));
        assertEquals(409, delete.getCode());

        int history = jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select count(*) from paper_status_history " +
                            "where paper_id = ? and to_status = 'SUBMITTED'")) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getInt(1);
                }
            }
        });
        assertEquals(1, history);
    }

    @Test
    void triggerRejectsIncompleteSubmissionWhenServiceIsBypassed() {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setAuthors(List.of());
        request.setKeywords(List.of());
        long paperId = createDraft(request);

        // 绕过 PaperService 预检，直接调用 DAO 改状态，验证数据库触发器兜底
        DataAccessException exception = assertThrows(DataAccessException.class,
                () -> jdbcHelper.inTransaction(connection ->
                        paperDao.updateStatus(connection, paperId, userId, "SUBMITTED")));
        String message = SqlErrors.rootMessage(exception);
        assertNotNull(message);
        assertTrue(message.contains("论文"));
        assertEquals("DRAFT", paperService.getDetail(userId, paperId).getStatus());
    }

    @Test
    void otherUserCannotAccessPaper() {
        long paperId = createDraft(fullRequest("权限测试", "Permission Test"));
        long otherUserId = createUser("paper_test_other_" + UUID.randomUUID() + "@example.com");

        BusinessException detail = assertThrows(BusinessException.class,
                () -> paperService.getDetail(otherUserId, paperId));
        assertEquals(404, detail.getCode());

        BusinessException update = assertThrows(BusinessException.class,
                () -> paperService.updateDraft(otherUserId, paperId, fullRequest("越权", "Forbidden")));
        assertEquals(404, update.getCode());

        BusinessException delete = assertThrows(BusinessException.class,
                () -> paperService.deleteDraft(otherUserId, paperId));
        assertEquals(404, delete.getCode());
    }

    @Test
    void searchByEnglishChineseAndStatus() {
        long englishPaper = createDraft(fullRequest("中文数据库测试", "Database Transaction Indexing"));
        PaperSaveRequest otherRequest = fullRequest("另一个论文", "Machine Learning Study");
        otherRequest.setKeywords(List.of(
                keyword("机器学习", "Machine Learning"),
                keyword("神经网络", "Neural Network"),
                keyword("图像", "Image")
        ));
        long otherPaper = createDraft(otherRequest);

        List<PaperListItemResponse> english = paperService.list(userId, "transaction", null);
        assertTrue(english.stream().anyMatch(item -> item.getId() == englishPaper));

        List<PaperListItemResponse> chinese = paperService.list(userId, "数据库", null);
        assertTrue(chinese.stream().anyMatch(item -> item.getId() == englishPaper));
        assertTrue(chinese.stream().noneMatch(item -> item.getId() == otherPaper));

        List<PaperListItemResponse> drafts = paperService.list(userId, null, "DRAFT");
        assertEquals(2, drafts.size());

        List<PaperListItemResponse> submitted = paperService.list(userId, null, "SUBMITTED");
        assertTrue(submitted.isEmpty());
    }

    @Test
    void duplicateCorrespondingEmailRejected() {
        PaperSaveRequest request = fullRequest("通讯邮箱重复", "Duplicate Email");
        request.setAuthors(List.of(
                author("张三", "same@example.com", true, 1, false),
                author("李四", "same@example.com", true, 2, false)
        ));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paperService.createDraft(userId, request));
        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("邮箱"));
    }

    @Test
    void authorWithoutAffiliationRejected() {
        PaperSaveRequest request = fullRequest("缺单位", "No Affiliation");
        PaperSaveRequest.Author author = author("张三", "zhangsan@example.com", true, 1, false);
        author.setAffiliations(List.of());
        request.setAuthors(List.of(author));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paperService.createDraft(userId, request));
        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("署名单位"));
    }

    @Test
    void moreThanFiveKeywordsRejected() {
        PaperSaveRequest request = fullRequest("关键词过多", "Too Many Keywords");
        request.setKeywords(List.of(
                keyword("一", "One"),
                keyword("二", "Two"),
                keyword("三", "Three"),
                keyword("四", "Four"),
                keyword("五", "Five"),
                keyword("六", "Six")
        ));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> paperService.createDraft(userId, request));
        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("最多 5"));
    }

    private long createDraft(PaperSaveRequest request) {
        PaperDetailResponse detail = paperService.createDraft(userId, request);
        paperIds.add(detail.getId());
        return detail.getId();
    }

    private long createUser(String email) {
        return jdbcHelper.inTransaction(connection -> userDao.insert(connection, email, "test"));
    }

    private MockMultipartFile pdf(String name) {
        return new MockMultipartFile(
                "file", name, "application/pdf", "hello".getBytes(StandardCharsets.UTF_8));
    }

    private PaperSaveRequest fullRequest(String titleZh, String titleEn) {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setTitleZh(titleZh);
        request.setTitleEn(titleEn);
        request.setAbstractZh("中文摘要");
        request.setAbstractEn("English abstract");
        request.setAuthors(List.of(author("张三", "zhangsan@example.com", true, 1, true)));
        request.setKeywords(List.of(
                keyword("数据库", "Database"),
                keyword("事务", "Transaction"),
                keyword("索引", "Index")
        ));
        return request;
    }

    private PaperSaveRequest.Author author(String name,
                                           String email,
                                           boolean corresponding,
                                           Integer correspondingOrder,
                                           boolean coFirst) {
        PaperSaveRequest.Author author = new PaperSaveRequest.Author();
        author.setName(name);
        author.setNamePinyin("Pinyin");
        author.setEmail(email);
        author.setCorresponding(corresponding);
        author.setCorrespondingOrder(correspondingOrder);
        author.setCoFirst(coFirst);

        PaperSaveRequest.Affiliation affiliation = new PaperSaveRequest.Affiliation();
        affiliation.setAffiliationName("某大学计算机学院");
        affiliation.setPostalCode("510000");
        author.setAffiliations(List.of(affiliation));
        return author;
    }

    private PaperSaveRequest.Keyword keyword(String zh, String en) {
        PaperSaveRequest.Keyword keyword = new PaperSaveRequest.Keyword();
        keyword.setKeywordZh(zh);
        keyword.setKeywordEn(en);
        return keyword;
    }
}
