package com.confhub.reviewer.bidding;

import com.confhub.admin.paper.dto.AdminCandidateItem;
import com.confhub.admin.paper.dto.AdminReviewRoundResponse;
import com.confhub.admin.paper.dto.AssignReviewerRequest;
import com.confhub.admin.paper.dto.CreateRoundRequest;
import com.confhub.admin.paper.service.AdminReviewPlanService;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperSaveRequest;
import com.confhub.paper.service.PaperFileService;
import com.confhub.paper.service.PaperService;
import com.confhub.reviewer.bidding.dto.BidRequest;
import com.confhub.reviewer.bidding.dto.ConflictRequest;
import com.confhub.reviewer.bidding.dto.ReviewBiddingItem;
import com.confhub.reviewer.bidding.service.ReviewBiddingService;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ReviewBiddingServiceIntegrationTest {

    private static final String USER_PREFIX = "bid_test_";

    @Autowired
    private ReviewBiddingService reviewBiddingService;

    @Autowired
    private AdminReviewPlanService adminReviewPlanService;

    @Autowired
    private PaperService paperService;

    @Autowired
    private PaperFileService paperFileService;

    @Autowired
    private JdbcHelper jdbcHelper;

    @Autowired
    private UserDao userDao;

    private long adminId;
    private long authorId;
    private String authorEmail;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        adminId = createUser(USER_PREFIX + "admin_" + UUID.randomUUID() + "@example.com");
        insertRole(adminId, "ADMIN");
        authorId = createUser(USER_PREFIX + "author_" + UUID.randomUUID() + "@example.com");
        insertRole(authorId, "AUTHOR");
        authorEmail = USER_PREFIX + "paper_author_" + UUID.randomUUID() + "@example.com";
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
            exec(connection, "delete from mail_outbox where to_email like '" + USER_PREFIX + "%'");
            exec(connection, "delete from users where email like '" + USER_PREFIX + "%'");
            return null;
        });
    }

    @Test
    void bidLifecycleAndInvalidPreference() {
        long paperId = createSubmittedPaper(authorId, authorEmail);
        long reviewerId = createReviewer("竞标专家", USER_PREFIX + "r1_" + UUID.randomUUID()
                + "@example.com", "某大学", 5, keywords3());

        List<ReviewBiddingItem> before = reviewBiddingService.list(reviewerId);
        ReviewBiddingItem item = find(before, paperId);
        assertEquals(null, item.bidPreference());
        assertFalse(item.declaredConflict());

        reviewBiddingService.putBid(reviewerId, paperId,
                new BidRequest("EAGER", "方向非常匹配"));
        item = find(reviewBiddingService.list(reviewerId), paperId);
        assertEquals("EAGER", item.bidPreference());
        assertEquals("方向非常匹配", item.bidNote());

        reviewBiddingService.putBid(reviewerId, paperId,
                new BidRequest("WILLING", "可以评审"));
        item = find(reviewBiddingService.list(reviewerId), paperId);
        assertEquals("WILLING", item.bidPreference());

        assertThrows(BusinessException.class, () -> reviewBiddingService.putBid(
                reviewerId, paperId, new BidRequest("MAYBE", null)));

        reviewBiddingService.deleteBid(reviewerId, paperId);
        assertEquals(null, find(reviewBiddingService.list(reviewerId), paperId).bidPreference());
    }

    @Test
    void cannotBidOwnPaper() {
        long reviewerId = createReviewer("作者本人", USER_PREFIX + "self_" + UUID.randomUUID()
                + "@example.com", "某大学", 5, keywords3());
        String reviewerEmail = emailOf(reviewerId);
        long paperId = createSubmittedPaper(reviewerId, reviewerEmail);

        assertTrue(reviewBiddingService.list(reviewerId).stream()
                .noneMatch(item -> item.paperId() == paperId));
        assertThrows(BusinessException.class, () ->
                reviewBiddingService.putBid(reviewerId, paperId, new BidRequest("EAGER", null)));
    }

    @Test
    void declaredConflictExcludesCandidateAndManualAdd() {
        long paperId = createSubmittedPaper(authorId, authorEmail);
        long reviewerId = createReviewer("冲突专家", USER_PREFIX + "coi_" + UUID.randomUUID()
                + "@example.com", "某大学", 5, keywords3());

        reviewBiddingService.declareConflict(reviewerId, paperId,
                new ConflictRequest("同一课题组"));

        AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                paperId, roundRequest(2));
        AdminCandidateItem candidate = findCandidate(round, reviewerId);
        assertTrue(candidate.isDeclaredConflict());
        assertFalse(candidate.isEligible());
        assertTrue(candidate.getReason().contains("冲突"));

        AssignReviewerRequest request = new AssignReviewerRequest();
        request.setReviewerId(reviewerId);
        assertThrows(BusinessException.class, () ->
                adminReviewPlanService.addAssignment(
                        adminId, paperId, round.getRoundId(), request));
    }

    @Test
    void bidChangesCandidateScore() {
        long paperId = createSubmittedPaper(authorId, authorEmail);
        long reviewerId = createReviewer("评分专家", USER_PREFIX + "score_" + UUID.randomUUID()
                + "@example.com", "某大学", 5, keywords3());

        AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                paperId, roundRequest(1));
        AdminCandidateItem neutral = findCandidate(round, reviewerId);
        assertEquals(90.0, neutral.getScore());

        reviewBiddingService.putBid(reviewerId, paperId, new BidRequest("EAGER", null));
        AdminCandidateItem eager = findCandidate(
                adminReviewPlanService.getRound(paperId, round.getRoundId()), reviewerId);
        assertEquals(20.0, eager.getBidScore());
        assertEquals(100.0, eager.getScore());
    }

    @Test
    void autoAssignPrefersEagerBid() {
        long paperId = createSubmittedPaper(authorId, authorEmail);
        long eager = createReviewer("积极专家", USER_PREFIX + "eager_" + UUID.randomUUID()
                + "@example.com", "某大学", 5, keywords3());
        long reluctant = createReviewer("勉强专家", USER_PREFIX + "reluctant_" + UUID.randomUUID()
                + "@example.com", "另一所大学", 5, keywords3());
        reviewBiddingService.putBid(eager, paperId, new BidRequest("EAGER", null));
        reviewBiddingService.putBid(reluctant, paperId, new BidRequest("RELUCTANT", null));

        AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                paperId, roundRequest(1));
        AdminReviewRoundResponse assigned = adminReviewPlanService.autoAssign(
                adminId, paperId, round.getRoundId());

        assertEquals(1, assigned.getAssignments().size());
        assertEquals(emailOf(eager), assigned.getAssignments().get(0).getReviewerEmail());
    }

    private long createUser(String email) {
        return jdbcHelper.inTransaction(connection ->
                userDao.insert(connection, email, "not-a-real-hash"));
    }

    private void insertRole(long userId, String role) {
        jdbcHelper.inTransaction(connection -> {
            exec(connection, "insert into user_roles (user_id, role) values ("
                    + userId + ",'" + role + "')");
            return null;
        });
    }

    private long createReviewer(String name, String email, String unit,
                                int maxPapers, List<String[]> keywords) {
        long userId = createUser(email);
        insertRole(userId, "REVIEWER");
        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement profile = connection.prepareStatement(
                    "insert into user_profiles (user_id, real_name, work_unit) values (?, ?, ?)")) {
                profile.setLong(1, userId);
                profile.setString(2, name);
                profile.setString(3, unit);
                profile.executeUpdate();
            }
            try (PreparedStatement reviewer = connection.prepareStatement(
                    "insert into reviewer_profiles (user_id, max_papers, available) " +
                            "values (?, ?, true)")) {
                reviewer.setLong(1, userId);
                reviewer.setInt(2, maxPapers);
                reviewer.executeUpdate();
            }
            for (String[] keyword : keywords) {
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

    private long createSubmittedPaper(long submitterId, String paperAuthorEmail) {
        PaperDetailResponse detail = paperService.createDraft(submitterId, fullRequest(paperAuthorEmail));
        long paperId = detail.getId();
        paperIds.add(paperId);
        paperFileService.upload(submitterId, paperId, "MAIN", pdf());
        paperService.submit(submitterId, paperId);
        return paperId;
    }

    private ReviewBiddingItem find(List<ReviewBiddingItem> items, long paperId) {
        return items.stream().filter(item -> item.paperId() == paperId)
                .findFirst().orElseThrow();
    }

    private AdminCandidateItem findCandidate(AdminReviewRoundResponse round, long reviewerId) {
        return round.getCandidates().stream()
                .filter(item -> item.getReviewerId() == reviewerId)
                .findFirst().orElseThrow();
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

    private MockMultipartFile pdf() {
        return new MockMultipartFile("file", "main.pdf", "application/pdf",
                "hello".getBytes(StandardCharsets.UTF_8));
    }

    private List<String[]> keywords3() {
        return List.of(
                new String[]{"数据库", "Database"},
                new String[]{"事务", "Transaction"},
                new String[]{"索引", "Index"});
    }

    private PaperSaveRequest fullRequest(String paperAuthorEmail) {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setTitleZh("竞标测试论文");
        request.setTitleEn("Bidding Test Paper");
        request.setAbstractZh("中文摘要");
        request.setAbstractEn("English abstract");

        PaperSaveRequest.Author author = new PaperSaveRequest.Author();
        author.setName("张三");
        author.setEmail(paperAuthorEmail);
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
        try (java.sql.Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }
}
