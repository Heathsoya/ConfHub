package com.confhub.review;

import com.confhub.admin.paper.dto.AdminAssignmentItem;
import com.confhub.admin.paper.dto.AdminReviewRoundResponse;
import com.confhub.admin.paper.dto.CreateRoundRequest;
import com.confhub.admin.paper.dto.DecisionRequest;
import com.confhub.admin.paper.dto.RevisionRequest;
import com.confhub.admin.paper.service.AdminPaperService;
import com.confhub.admin.paper.service.AdminReviewPlanService;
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
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class MultiRoundReviewIntegrationTest {

    private static final String USER_PREFIX = "multi_test_";

    @Autowired
    private PaperService paperService;

    @Autowired
    private PaperFileService paperFileService;

    @Autowired
    private AdminReviewPlanService adminReviewPlanService;

    @Autowired
    private AdminPaperService adminPaperService;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    private long adminId;
    private long authorId;
    private long reviewer1;
    private long reviewer2;
    private String authorEmail;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        adminId = createUser(USER_PREFIX + "admin_" + UUID.randomUUID() + "@example.com");
        addRole(adminId, "ADMIN");
        authorId = createUser(USER_PREFIX + "author_" + UUID.randomUUID() + "@example.com");
        addRole(authorId, "AUTHOR");
        authorEmail = USER_PREFIX + "paper_author_" + UUID.randomUUID() + "@example.com";
        reviewer1 = createReviewer("评审甲");
        reviewer2 = createReviewer("评审乙");
    }

    @AfterEach
    void cleanup() {
        for (Long paperId : paperIds) {
            try {
                paperFileService.deletePaperDirectory(paperId);
            } catch (RuntimeException ignored) {
                // 清理失败不影响测试
            }
        }
        jdbcHelper.withConnection(connection -> {
            for (Long paperId : paperIds) {
                exec(connection, "delete from notifications where related_type = 'PAPER' " +
                        "and related_id = " + paperId);
            }
            exec(connection, "delete from papers where submitter_id in " +
                    "(select id from users where email like '" + USER_PREFIX + "%')");
            exec(connection, "delete from mail_outbox where to_email like '"
                    + USER_PREFIX + "%'");
            exec(connection, "delete from users where email like '" + USER_PREFIX + "%'");
            return null;
        });
    }

    @Test
    void revisionFlowCreatesSecondRoundAndAllowsDecision() {
        long paperId = createSubmittedPaper();

        AdminReviewRoundResponse round1 = adminReviewPlanService.createRound(
                paperId, roundRequest(2));
        adminReviewPlanService.autoAssign(adminId, paperId, round1.getRoundId());
        AdminReviewRoundResponse published1 = adminReviewPlanService.publish(
                adminId, paperId, round1.getRoundId());
        submitAllReviews(published1);
        assertEquals("REVIEW_RETURNED", statusOf(paperId));

        // 意见返回后、管理员要求修改前，作者不能改文件
        assertThrows(BusinessException.class, () ->
                paperFileService.upload(authorId, paperId, "MAIN", pdf("too-early.pdf")));

        adminPaperService.requestRevision(adminId, paperId, revisionRequest("请补充实验对比"));
        assertEquals("REVISION_REQUESTED", statusOf(paperId));

        paperFileService.upload(authorId, paperId, "MAIN", pdf("revised.pdf"));
        paperService.submit(authorId, paperId);
        assertEquals("SUBMITTED", statusOf(paperId));

        AdminReviewRoundResponse round2 = adminReviewPlanService.createRound(
                paperId, roundRequest(2));
        assertEquals(2, round2.getRoundNo());
        adminReviewPlanService.autoAssign(adminId, paperId, round2.getRoundId());
        AdminReviewRoundResponse published2 = adminReviewPlanService.publish(
                adminId, paperId, round2.getRoundId());
        submitAllReviews(published2);
        assertEquals("REVIEW_RETURNED", statusOf(paperId));

        // 两轮各 2 份评审都保留
        assertEquals(4, reviewCount(paperId));
        assertEquals(2, roundCount(paperId));

        DecisionRequest decision = new DecisionRequest();
        decision.setDecision("ACCEPTED");
        adminPaperService.decide(adminId, paperId, decision);
        assertEquals("ACCEPTED", statusOf(paperId));
    }

    @Test
    void requestRevisionRejectsPaperNotReturned() {
        long paperId = createSubmittedPaper();
        assertEquals("SUBMITTED", statusOf(paperId));
        assertThrows(BusinessException.class, () ->
                adminPaperService.requestRevision(adminId, paperId, revisionRequest("x")));
    }

    private void submitAllReviews(AdminReviewRoundResponse round) {
        for (AdminAssignmentItem assignment : round.getAssignments()) {
            long reviewerId = emailOf(reviewer1).equals(assignment.getReviewerEmail())
                    ? reviewer1 : reviewer2;
            reviewService.submitReview(reviewerId, assignment.getAssignmentId(), validReview());
        }
    }

    private long createSubmittedPaper() {
        PaperDetailResponse detail = paperService.createDraft(authorId, fullRequest());
        long paperId = detail.getId();
        paperIds.add(paperId);
        paperFileService.upload(authorId, paperId, "MAIN", pdf("main.pdf"));
        paperService.submit(authorId, paperId);
        return paperId;
    }

    private long createUser(String email) {
        return jdbcHelper.inTransaction(connection -> userDao.insert(connection, email, "test"));
    }

    private void addRole(long userId, String role) {
        jdbcHelper.inTransaction(connection -> {
            exec(connection, "insert into user_roles (user_id, role) values (" +
                    userId + ",'" + role + "')");
            return null;
        });
    }

    private long createReviewer(String name) {
        long userId = createUser(USER_PREFIX + "reviewer_" + UUID.randomUUID() + "@example.com");
        addRole(userId, "REVIEWER");
        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement profile = connection.prepareStatement(
                    "insert into user_profiles (user_id, real_name, work_unit) " +
                            "values (?, ?, '某大学')")) {
                profile.setLong(1, userId);
                profile.setString(2, name);
                profile.executeUpdate();
            }
            try (PreparedStatement reviewer = connection.prepareStatement(
                    "insert into reviewer_profiles (user_id, max_papers, available) " +
                            "values (?, 5, true)")) {
                reviewer.setLong(1, userId);
                reviewer.executeUpdate();
            }
            for (String[] keyword : keywords3()) {
                try (PreparedStatement insert = connection.prepareStatement(
                        "insert into reviewer_keywords (reviewer_id, keyword_zh, keyword_en) " +
                                "values (?, ?, ?)")) {
                    insert.setLong(1, userId);
                    insert.setString(2, keyword[0]);
                    insert.setString(3, keyword[1]);
                    insert.executeUpdate();
                }
            }
            return null;
        });
        return userId;
    }

    private String statusOf(long paperId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select status from papers where id = ?")) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
        });
    }

    private int reviewCount(long paperId) {
        return count("select count(*) from reviews r " +
                "join review_assignments ra on ra.id = r.assignment_id " +
                "join review_rounds rr on rr.id = ra.round_id where rr.paper_id = ?", paperId);
    }

    private int roundCount(long paperId) {
        return count("select count(*) from review_rounds where paper_id = ?", paperId);
    }

    private int count(String sql, long paperId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, paperId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getInt(1);
                }
            }
        });
    }

    private String emailOf(long userId) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select email from users where id = ?")) {
                statement.setLong(1, userId);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getString(1);
                }
            }
        });
    }

    private CreateRoundRequest roundRequest(int required) {
        CreateRoundRequest request = new CreateRoundRequest();
        request.setRequiredReviewers(required);
        return request;
    }

    private RevisionRequest revisionRequest(String comment) {
        RevisionRequest request = new RevisionRequest();
        request.setComment(comment);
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
        return request;
    }

    private MockMultipartFile pdf(String name) {
        return new MockMultipartFile("file", name, "application/pdf",
                "hello".getBytes(StandardCharsets.UTF_8));
    }

    private List<String[]> keywords3() {
        return List.of(
                new String[]{"数据库", "Database"},
                new String[]{"事务", "Transaction"},
                new String[]{"索引", "Index"});
    }

    private PaperSaveRequest fullRequest() {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setTitleZh("多轮评审测试论文");
        request.setTitleEn("Multi Round Test Paper");
        request.setAbstractZh("中文摘要");
        request.setAbstractEn("English abstract");

        PaperSaveRequest.Author author = new PaperSaveRequest.Author();
        author.setName("张三");
        author.setEmail(authorEmail);
        author.setCorresponding(true);
        author.setCorrespondingOrder(1);
        PaperSaveRequest.Affiliation affiliation = new PaperSaveRequest.Affiliation();
        affiliation.setAffiliationName("某大学");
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

    private void exec(java.sql.Connection connection, String sql) throws java.sql.SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }
}
