package com.confhub.admin.paper;

import com.confhub.admin.paper.dto.AdminPaperDetailResponse;
import com.confhub.admin.paper.dto.AdminPaperListItem;
import com.confhub.admin.paper.dto.DecisionRequest;
import com.confhub.admin.paper.service.AdminPaperService;
import com.confhub.common.api.PageResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperSaveRequest;
import com.confhub.paper.service.PaperFileService;
import com.confhub.paper.service.PaperService;
import com.confhub.review.dto.ReviewSubmitRequest;
import com.confhub.review.service.ReviewService;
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
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AdminPaperServiceIntegrationTest {

    @Autowired
    private AdminPaperService adminPaperService;

    @Autowired
    private PaperService paperService;

    @Autowired
    private PaperFileService paperFileService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    private long adminId;
    private long authorId;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        adminId = createUser("paper_test_admin_" + UUID.randomUUID() + "@example.com");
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
    void listSupportsFiltersPaginationAndSearch() {
        long draft = createDraft("Pagination 分页草稿", "Pagination Draft", "RESEARCH");
        long submitted = createSubmittedPaper("Pagination Submitted", "Pagination Submitted EN", "RESEARCH");
        long returned = createReviewReturnedPaper("Pagination Returned", "Pagination Returned EN", "APPLICATION");

        PageResponse<AdminPaperListItem> first = adminPaperService.list(null, null, null, 1, 2);
        assertEquals(3, first.getTotal());
        assertEquals(2, first.getItems().size());

        PageResponse<AdminPaperListItem> second = adminPaperService.list(null, null, null, 2, 2);
        assertEquals(1, second.getItems().size());

        PageResponse<AdminPaperListItem> drafts = adminPaperService.list(null, "DRAFT", null, 1, 20);
        assertTrue(drafts.getItems().stream().anyMatch(item -> item.getId() == draft));

        PageResponse<AdminPaperListItem> applications =
                adminPaperService.list(null, null, "APPLICATION", 1, 20);
        assertTrue(applications.getItems().stream().anyMatch(item -> item.getId() == returned));
        assertTrue(applications.getItems().stream().noneMatch(item -> item.getId() == submitted));

        PageResponse<AdminPaperListItem> english =
                adminPaperService.list("pagination submitted", null, null, 1, 20);
        assertTrue(english.getItems().stream().anyMatch(item -> item.getId() == submitted));

        PageResponse<AdminPaperListItem> chinese =
                adminPaperService.list("分页草稿", null, null, 1, 20);
        assertTrue(chinese.getItems().stream().anyMatch(item -> item.getId() == draft));
    }

    @Test
    void detailIncludesPaperReviewAndAssignmentData() {
        long paperId = createReviewReturnedPaper("详情论文", "Detail Paper", "RESEARCH");

        AdminPaperDetailResponse detail = adminPaperService.detail(paperId);
        assertEquals(paperId, detail.getPaper().getId());
        assertNotNull(detail.getSubmitterEmail());
        assertEquals(1, detail.getAssignments().size());
        assertEquals(1, detail.getReviews().size());
        assertEquals("ACCEPT", detail.getReviews().get(0).getReview().getRecommendation());
        assertNotNull(detail.getRound());
        assertEquals("COMPLETED", detail.getRound().getStatus());
        assertEquals(2, detail.getRound().getRequiredReviewers());
    }

    @Test
    void acceptDecisionUpdatesPaperAndHistory() {
        long paperId = createReviewReturnedPaper("录用论文", "Accept Paper", "RESEARCH");

        DecisionRequest request = new DecisionRequest();
        request.setDecision("ACCEPTED");
        request.setComment("同意录用");

        AdminPaperDetailResponse detail = adminPaperService.decide(adminId, paperId, request);
        assertEquals("ACCEPTED", detail.getPaper().getStatus());
        assertEquals("ACCEPTED", detail.getDecision());
        assertNotNull(detail.getDecidedAt());
        assertEquals("ACCEPTED", paperService.getDetail(authorId, paperId).getStatus());
        assertEquals(1, historyCount(paperId, "ACCEPTED"));
    }

    @Test
    void rejectRequiresComment() {
        long paperId = createReviewReturnedPaper("拒稿论文", "Reject Paper", "RESEARCH");

        DecisionRequest request = new DecisionRequest();
        request.setDecision("REJECTED");
        request.setComment("   ");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminPaperService.decide(adminId, paperId, request));
        assertEquals(400, exception.getCode());
        assertEquals("REVIEW_RETURNED", paperService.getDetail(authorId, paperId).getStatus());
    }

    @Test
    void decisionRejectsPaperNotReturned() {
        long paperId = createSubmittedPaper("未返回论文", "Not Returned", "RESEARCH");

        DecisionRequest request = new DecisionRequest();
        request.setDecision("ACCEPTED");
        request.setComment("提前录用");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminPaperService.decide(adminId, paperId, request));
        assertEquals(409, exception.getCode());
    }

    @Test
    void duplicateDecisionRejected() {
        long paperId = createReviewReturnedPaper("重复决定", "Duplicate Decision", "RESEARCH");

        DecisionRequest accept = new DecisionRequest();
        accept.setDecision("ACCEPTED");
        accept.setComment("录用");
        adminPaperService.decide(adminId, paperId, accept);

        DecisionRequest reject = new DecisionRequest();
        reject.setDecision("REJECTED");
        reject.setComment("改判");
        BusinessException exception = assertThrows(BusinessException.class,
                () -> adminPaperService.decide(adminId, paperId, reject));
        assertEquals(409, exception.getCode());
    }

    private long createDraft(String titleZh, String titleEn, String typeCode) {
        PaperSaveRequest request = fullRequest(titleZh, titleEn, typeCode);
        PaperDetailResponse detail = paperService.createDraft(authorId, request);
        paperIds.add(detail.getId());
        return detail.getId();
    }

    private long createSubmittedPaper(String titleZh, String titleEn, String typeCode) {
        long paperId = createDraft(titleZh, titleEn, typeCode);
        paperFileService.upload(authorId, paperId, "MAIN", pdf("main.pdf"));
        paperService.submit(authorId, paperId);
        return paperId;
    }

    private long createReviewReturnedPaper(String titleZh, String titleEn, String typeCode) {
        long paperId = createSubmittedPaper(titleZh, titleEn, typeCode);
        long reviewerId = createUser("paper_test_reviewer_" + UUID.randomUUID() + "@example.com");
        long roundId = createPublishedRound(paperId);
        long assignmentId = createAssignment(roundId, reviewerId);
        markUnderReview(paperId);

        ReviewSubmitRequest review = validReview();
        reviewService.submitReview(reviewerId, assignmentId, review);
        return paperId;
    }

    private long createUser(String email) {
        return jdbcHelper.inTransaction(connection -> userDao.insert(connection, email, "test"));
    }

    private long createPublishedRound(long paperId) {
        return jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "insert into review_rounds (paper_id, round_no, status, published_by, published_at) " +
                            "values (?, 1, 'PUBLISHED', ?, current_timestamp)",
                    Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, paperId);
                statement.setLong(2, authorId);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getLong(1);
                    }
                }
            }
            throw new SQLException("创建评审轮次失败");
        });
    }

    private long createAssignment(long roundId, long reviewerId) {
        return jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "insert into review_assignments " +
                            "(round_id, reviewer_id, assigned_by, status, is_auto) " +
                            "values (?, ?, ?, 'ASSIGNED', false)",
                    Statement.RETURN_GENERATED_KEYS)) {
                statement.setLong(1, roundId);
                statement.setLong(2, reviewerId);
                statement.setLong(3, authorId);
                statement.executeUpdate();
                try (ResultSet keys = statement.getGeneratedKeys()) {
                    if (keys.next()) {
                        return keys.getLong(1);
                    }
                }
            }
            throw new SQLException("创建评审分配失败");
        });
    }

    private void markUnderReview(long paperId) {
        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement update = connection.prepareStatement(
                    "update papers set status = 'UNDER_REVIEW' " +
                            "where id = ? and status = 'SUBMITTED'")) {
                update.setLong(1, paperId);
                if (update.executeUpdate() == 0) {
                    throw new SQLException("论文不在已提交状态");
                }
            }
            try (PreparedStatement history = connection.prepareStatement(
                    "insert into paper_status_history " +
                            "(paper_id, from_status, to_status, changed_by, remark) " +
                            "values (?, 'SUBMITTED', 'UNDER_REVIEW', ?, '测试分配')")) {
                history.setLong(1, paperId);
                history.setLong(2, authorId);
                history.executeUpdate();
            }
            return null;
        });
    }

    private int historyCount(long paperId, String toStatus) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select count(*) from paper_status_history " +
                            "where paper_id = ? and to_status = ?")) {
                statement.setLong(1, paperId);
                statement.setString(2, toStatus);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getInt(1);
                }
            }
        });
    }

    private MockMultipartFile pdf(String name) {
        return new MockMultipartFile(
                "file", name, "application/pdf", "hello".getBytes(StandardCharsets.UTF_8));
    }

    private PaperSaveRequest fullRequest(String titleZh, String titleEn, String typeCode) {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode(typeCode);
        request.setTitleZh(titleZh);
        request.setTitleEn(titleEn);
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

    private ReviewSubmitRequest validReview() {
        ReviewSubmitRequest request = new ReviewSubmitRequest();
        request.setTopicConformity("MATCH_WELL");
        request.setTopicCoverage("COMPREHENSIVE");
        request.setInnovation("SUFFICIENTLY");
        request.setIntegrality("GOOD");
        request.setLiteraryPresentation("MOSTLY_ACCESSIBLE");
        request.setTechnicalDepth("GENERALLY_KNOWLEDGEABLE");
        request.setPresentationEnglish("SATISFACTORY");
        request.setOverallOrganization("SATISFACTORY");
        request.setRecommendation("ACCEPT");
        request.setComments("总体意见：建议录用。");
        request.setDetailQuality(false);
        request.setDetailMajorRewrite(false);
        request.setDetailWrongTopic(false);
        return request;
    }
}
