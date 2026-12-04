package com.confhub.review;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperSaveRequest;
import com.confhub.paper.service.PaperFileService;
import com.confhub.paper.service.PaperService;
import com.confhub.review.dto.ReviewAssignmentDetailResponse;
import com.confhub.review.dto.ReviewResponse;
import com.confhub.review.dto.ReviewSubmitRequest;
import com.confhub.review.dto.ReviewWorkbenchItem;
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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ReviewServiceIntegrationTest {

    @Autowired
    private ReviewService reviewService;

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
    void workbenchReturnsOnlyOwnAssignments() {
        long paperId = createSubmittedPaper();
        long reviewer1 = createReviewer();
        long reviewer2 = createReviewer();
        long roundId = createPublishedRound(paperId);
        long assignmentId = createAssignment(roundId, reviewer1);
        markUnderReview(paperId);

        List<ReviewWorkbenchItem> items = reviewService.workbench(reviewer1);
        assertEquals(1, items.size());
        assertEquals(assignmentId, items.get(0).getAssignmentId());
        assertEquals(paperId, items.get(0).getPaperId());
        assertTrue(reviewService.workbench(reviewer2).isEmpty());
    }

    @Test
    void assignmentDetailContainsPaperAndNoReviewBeforeSubmit() {
        long paperId = createSubmittedPaper();
        long reviewer = createReviewer();
        long roundId = createPublishedRound(paperId);
        long assignmentId = createAssignment(roundId, reviewer);
        markUnderReview(paperId);

        ReviewAssignmentDetailResponse detail = reviewService.getAssignment(reviewer, assignmentId);
        assertEquals(paperId, detail.getPaper().getId());
        assertEquals("ASSIGNED", detail.getAssignmentStatus());
        assertNull(detail.getReview());
    }

    @Test
    void nonAssignedReviewerGets403() {
        long paperId = createSubmittedPaper();
        long reviewer = createReviewer();
        long otherReviewer = createReviewer();
        long roundId = createPublishedRound(paperId);
        long assignmentId = createAssignment(roundId, reviewer);
        markUnderReview(paperId);

        BusinessException detail = assertThrows(BusinessException.class,
                () -> reviewService.getAssignment(otherReviewer, assignmentId));
        assertEquals(403, detail.getCode());

        BusinessException submit = assertThrows(BusinessException.class,
                () -> reviewService.submitReview(otherReviewer, assignmentId, validReview()));
        assertEquals(403, submit.getCode());
    }

    @Test
    void submitReviewKeepsPaperUnderReviewUntilAllReviewsDone() {
        long paperId = createSubmittedPaper();
        long reviewer1 = createReviewer();
        long reviewer2 = createReviewer();
        long roundId = createPublishedRound(paperId);
        long assignment1 = createAssignment(roundId, reviewer1);
        long assignment2 = createAssignment(roundId, reviewer2);
        markUnderReview(paperId);

        ReviewResponse review = reviewService.submitReview(reviewer1, assignment1, validReview());
        assertEquals("ACCEPT", review.getRecommendation());
        assertNotNull(review.getSubmittedAt());

        ReviewAssignmentDetailResponse submitted = reviewService.getAssignment(reviewer1, assignment1);
        assertEquals("SUBMITTED", submitted.getAssignmentStatus());
        assertNotNull(submitted.getReview());
        assertEquals("UNDER_REVIEW", paperService.getDetail(authorId, paperId).getStatus());
        assertEquals("PUBLISHED", roundStatus(roundId));

        ReviewAssignmentDetailResponse pending = reviewService.getAssignment(reviewer2, assignment2);
        assertEquals("ASSIGNED", pending.getAssignmentStatus());
    }

    @Test
    void allReviewsSubmittedMarksPaperReturned() {
        long paperId = createSubmittedPaper();
        long reviewer1 = createReviewer();
        long reviewer2 = createReviewer();
        long roundId = createPublishedRound(paperId);
        long assignment1 = createAssignment(roundId, reviewer1);
        long assignment2 = createAssignment(roundId, reviewer2);
        markUnderReview(paperId);

        reviewService.submitReview(reviewer1, assignment1, validReview());
        reviewService.submitReview(reviewer2, assignment2, validReview());

        assertEquals("REVIEW_RETURNED", paperService.getDetail(authorId, paperId).getStatus());
        assertEquals("COMPLETED", roundStatus(roundId));
        assertEquals(1, historyCount(paperId, "REVIEW_RETURNED"));
        assertEquals("SUBMITTED",
                reviewService.getAssignment(reviewer1, assignment1).getAssignmentStatus());
        assertEquals("SUBMITTED",
                reviewService.getAssignment(reviewer2, assignment2).getAssignmentStatus());
    }

    @Test
    void duplicateSubmissionRejected() {
        long paperId = createSubmittedPaper();
        long reviewer = createReviewer();
        long roundId = createPublishedRound(paperId);
        long assignmentId = createAssignment(roundId, reviewer);
        markUnderReview(paperId);

        reviewService.submitReview(reviewer, assignmentId, validReview());
        BusinessException duplicate = assertThrows(BusinessException.class,
                () -> reviewService.submitReview(reviewer, assignmentId, validReview()));
        assertEquals(409, duplicate.getCode());
    }

    @Test
    void invalidReviewsRejected() {
        long paperId = createSubmittedPaper();
        long reviewer = createReviewer();
        long roundId = createPublishedRound(paperId);
        long assignmentId = createAssignment(roundId, reviewer);
        markUnderReview(paperId);

        ReviewSubmitRequest blankComments = validReview();
        blankComments.setComments("   ");
        assertBadRequest(() -> reviewService.submitReview(reviewer, assignmentId, blankComments));

        ReviewSubmitRequest badEnum = validReview();
        badEnum.setTopicConformity("BAD_VALUE");
        assertBadRequest(() -> reviewService.submitReview(reviewer, assignmentId, badEnum));

        ReviewSubmitRequest rejectWithoutDetail = validReview();
        rejectWithoutDetail.setRecommendation("REJECT");
        rejectWithoutDetail.setDetailQuality(true);
        rejectWithoutDetail.setDetailedComments(null);
        assertBadRequest(() -> reviewService.submitReview(reviewer, assignmentId, rejectWithoutDetail));

        ReviewSubmitRequest rejectWithoutReason = validReview();
        rejectWithoutReason.setRecommendation("REJECT");
        rejectWithoutReason.setDetailedComments("需要大改");
        assertBadRequest(() -> reviewService.submitReview(reviewer, assignmentId, rejectWithoutReason));

        ReviewSubmitRequest acceptWithReason = validReview();
        acceptWithReason.setDetailQuality(true);
        assertBadRequest(() -> reviewService.submitReview(reviewer, assignmentId, acceptWithReason));
    }

    @Test
    void assignedReviewerCanReadPaperAndFileOthersCannot() throws Exception {
        long paperId = createSubmittedPaper();
        long reviewer = createReviewer();
        long otherReviewer = createReviewer();
        long roundId = createPublishedRound(paperId);
        createAssignment(roundId, reviewer);
        markUnderReview(paperId);
        long mainFileId = mainFileId(paperId);

        assertEquals(paperId, paperService.getDetailForReviewer(reviewer, paperId).getId());
        BusinessException detail = assertThrows(BusinessException.class,
                () -> paperService.getDetailForReviewer(otherReviewer, paperId));
        assertEquals(403, detail.getCode());

        PaperFileService.Download download = paperFileService.download(reviewer, paperId, mainFileId);
        assertTrue(download.getResource().exists());
        BusinessException file = assertThrows(BusinessException.class,
                () -> paperFileService.download(otherReviewer, paperId, mainFileId));
        assertEquals(404, file.getCode());
    }

    @Test
    void paperNotUnderReviewRejected() {
        long paperId = createSubmittedPaper();
        long reviewer = createReviewer();
        long roundId = createPublishedRound(paperId);
        long assignmentId = createAssignment(roundId, reviewer);

        // 故意不置 UNDER_REVIEW，论文仍是 SUBMITTED
        BusinessException exception = assertThrows(BusinessException.class,
                () -> reviewService.submitReview(reviewer, assignmentId, validReview()));
        assertEquals(409, exception.getCode());
    }

    private void assertBadRequest(Runnable action) {
        BusinessException exception = assertThrows(BusinessException.class, action::run);
        assertEquals(400, exception.getCode());
    }

    private long createSubmittedPaper() {
        PaperSaveRequest request = fullRequest();
        PaperDetailResponse detail = paperService.createDraft(authorId, request);
        long paperId = detail.getId();
        paperIds.add(paperId);
        paperFileService.upload(authorId, paperId, "MAIN", pdf("main.pdf"));
        paperService.submit(authorId, paperId);
        return paperId;
    }

    private long createUser(String email) {
        return jdbcHelper.inTransaction(connection -> userDao.insert(connection, email, "test"));
    }

    private long createReviewer() {
        return createUser("paper_test_reviewer_" + UUID.randomUUID() + "@example.com");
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

    private String roundStatus(long roundId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select status from review_rounds where id = ?")) {
                statement.setLong(1, roundId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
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

    private long mainFileId(long paperId) {
        return paperService.getDetail(authorId, paperId).getFiles().stream()
                .filter(file -> "MAIN".equals(file.getFileType()))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private MockMultipartFile pdf(String name) {
        return new MockMultipartFile(
                "file", name, "application/pdf", "hello".getBytes(StandardCharsets.UTF_8));
    }

    private PaperSaveRequest fullRequest() {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setTitleZh("评审测试论文");
        request.setTitleEn("Review Test Paper");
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
        request.setComments("总体意见：结构清晰，建议录用。");
        request.setDetailQuality(false);
        request.setDetailMajorRewrite(false);
        request.setDetailWrongTopic(false);
        return request;
    }
}
