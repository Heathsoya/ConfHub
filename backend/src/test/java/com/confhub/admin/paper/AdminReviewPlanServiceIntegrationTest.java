package com.confhub.admin.paper;

import com.confhub.admin.paper.dto.AdminAssignmentItem;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AdminReviewPlanServiceIntegrationTest {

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
    private String paperAuthorEmail;
    private final List<Long> paperIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        adminId = createUser("paper_test_admin_" + UUID.randomUUID() + "@example.com");
        authorId = createUser("paper_test_author_" + UUID.randomUUID() + "@example.com");
        paperAuthorEmail = "paper_test_paper_author_" + UUID.randomUUID() + "@example.com";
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
    void createRoundIsDraftAndReusable() {
        long paperId = createSubmittedPaper();
        AdminReviewRoundResponse first = adminReviewPlanService.createRound(
                paperId, roundRequest(3));

        assertEquals("DRAFT", first.getStatus());
        assertEquals(3, first.getRequiredReviewers());
        assertEquals(1, first.getRoundNo());

        AdminReviewRoundResponse second = adminReviewPlanService.createRound(
                paperId, roundRequest(2));
        assertEquals(first.getRoundId(), second.getRoundId());
        assertEquals(2, second.getRequiredReviewers());
    }

    @Test
    void candidatesScoreAndExcludeConflictsAndFullLoad() {
        long paperId = createSubmittedPaper();
        long strong = createReviewer("强匹配", "paper_test_strong_" + UUID.randomUUID()
                + "@example.com", "某大学计算机学院", 5, true, keywords3());
        long weak = createReviewer("弱匹配", "paper_test_weak_" + UUID.randomUUID()
                + "@example.com", "另一所大学", 5, true, List.<String[]>of(new String[]{"数据库", "Database"}));
        long coi = createReviewer("冲突专家", paperAuthorEmail, "某大学计算机学院",
                5, true, keywords3());
        long full = createReviewer("满负载", "paper_test_full_" + UUID.randomUUID()
                + "@example.com", "某大学", 0, true, keywords3());

        AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                paperId, roundRequest(2));

        AdminCandidateItem strongItem = findCandidate(round, strong);
        assertEquals(3, strongItem.getKeywordMatches());
        // 关键词 60 + 未竞标按 NEUTRAL 10 + 负载 20 = 90
        assertEquals(90.0, strongItem.getScore());
        assertEquals(60.0, strongItem.getKeywordScore());
        assertEquals(10.0, strongItem.getBidScore());
        assertEquals(20.0, strongItem.getLoadScore());
        assertTrue(strongItem.isEligible());

        AdminCandidateItem weakItem = findCandidate(round, weak);
        assertEquals(1, weakItem.getKeywordMatches());
        assertTrue(weakItem.getScore() < 100.0);
        assertTrue(weakItem.isEligible());

        AdminCandidateItem coiItem = findCandidate(round, coi);
        assertTrue(coiItem.isAuthorEmailConflict());
        assertFalse(coiItem.isEligible());
        assertTrue(coiItem.getReason().contains("冲突"));

        AdminCandidateItem fullItem = findCandidate(round, full);
        assertFalse(fullItem.isEligible());
        assertTrue(fullItem.getReason().contains("负载"));
    }

    @Test
    void autoAssignFillsRemainingAndIsIdempotent() {
        long paperId = createSubmittedPaper();
        long strong = createReviewer("强匹配", "paper_test_strong_" + UUID.randomUUID()
                + "@example.com", "某大学计算机学院", 5, true, keywords3());
        long weak = createReviewer("弱匹配", "paper_test_weak_" + UUID.randomUUID()
                + "@example.com", "另一所大学", 5, true, List.<String[]>of(new String[]{"数据库", "Database"}));
        createReviewer("冲突专家", paperAuthorEmail, "某大学计算机学院", 5, true, keywords3());

        AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                paperId, roundRequest(2));
        AdminReviewRoundResponse assigned = adminReviewPlanService.autoAssign(
                adminId, paperId, round.getRoundId());

        assertEquals(2, assigned.getAssignments().size());
        assertNotNull(findAssignment(assigned, strong));
        assertNotNull(findAssignment(assigned, weak));

        AdminReviewRoundResponse again = adminReviewPlanService.autoAssign(
                adminId, paperId, round.getRoundId());
        assertEquals(2, again.getAssignments().size());
    }

    @Test
    void manualAddRejectsConflictAndSupportsRemove() {
        long paperId = createSubmittedPaper();
        createReviewer("强匹配", "paper_test_strong_" + UUID.randomUUID()
                + "@example.com", "某大学计算机学院", 5, true, keywords3());
        long coi = createReviewer("冲突专家", paperAuthorEmail, "某大学计算机学院",
                5, true, keywords3());
        long full = createReviewer("满负载", "paper_test_full_" + UUID.randomUUID()
                + "@example.com", "某大学", 0, true, keywords3());
        long extra = createReviewer("可添加", "paper_test_extra_" + UUID.randomUUID()
                + "@example.com", "某大学", 5, true, keywords3());

        AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                paperId, roundRequest(2));

        assertThrows(BusinessException.class, () ->
                adminReviewPlanService.addAssignment(adminId, paperId, round.getRoundId(),
                        assignRequest(coi)));
        assertThrows(BusinessException.class, () ->
                adminReviewPlanService.addAssignment(adminId, paperId, round.getRoundId(),
                        assignRequest(full)));

        AdminReviewRoundResponse added = adminReviewPlanService.addAssignment(
                adminId, paperId, round.getRoundId(), assignRequest(extra));
        AdminAssignmentItem assignment = findAssignment(added, extra);
        assertNotNull(assignment);

        AdminReviewRoundResponse removed = adminReviewPlanService.removeAssignment(
                paperId, round.getRoundId(), assignment.getAssignmentId());
        assertEquals(0, removed.getAssignments().size());
    }

    @Test
    void publishMarksPaperUnderReviewAndLocksRound() {
        long paperId = createSubmittedPaper();
        createReviewer("强匹配", "paper_test_strong_" + UUID.randomUUID()
                + "@example.com", "某大学计算机学院", 5, true, keywords3());
        createReviewer("弱匹配", "paper_test_weak_" + UUID.randomUUID()
                + "@example.com", "另一所大学", 5, true, List.<String[]>of(new String[]{"数据库", "Database"}));

        AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                paperId, roundRequest(2));
        adminReviewPlanService.autoAssign(adminId, paperId, round.getRoundId());
        AdminReviewRoundResponse published = adminReviewPlanService.publish(
                adminId, paperId, round.getRoundId());

        assertEquals("PUBLISHED", published.getStatus());
        assertEquals("UNDER_REVIEW", paperService.getDetail(authorId, paperId).getStatus());
        assertEquals(1, historyCount(paperId, "UNDER_REVIEW"));

        assertThrows(BusinessException.class, () ->
                adminReviewPlanService.autoAssign(adminId, paperId, round.getRoundId()));
        assertThrows(BusinessException.class, () ->
                adminReviewPlanService.createRound(paperId, roundRequest(2)));
    }

    @Test
    void shortageWritesAlertAndStillAllowsPublish() {
        long paperId = createSubmittedPaper();
        createReviewer("强匹配", "paper_test_strong_" + UUID.randomUUID()
                + "@example.com", "某大学计算机学院", 5, true, keywords3());
        createReviewer("弱匹配", "paper_test_weak_" + UUID.randomUUID()
                + "@example.com", "另一所大学", 5, true, List.<String[]>of(new String[]{"数据库", "Database"}));
        createReviewer("冲突专家", paperAuthorEmail, "某大学计算机学院", 5, true, keywords3());

        AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                paperId, roundRequest(3));
        AdminReviewRoundResponse assigned = adminReviewPlanService.autoAssign(
                adminId, paperId, round.getRoundId());
        assertEquals(2, assigned.getAssignments().size());
        assertTrue(assigned.getWarnings().stream().anyMatch(w -> w.contains("还缺")));

        assertEquals(1, alertCount(paperId, "REVIEWER_SHORTAGE"));
        AdminReviewRoundResponse published = adminReviewPlanService.publish(
                adminId, paperId, round.getRoundId());
        assertEquals("PUBLISHED", published.getStatus());
        assertEquals(1, alertCount(paperId, "REVIEWER_SHORTAGE"));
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

    private long createReviewer(String name,
                                String email,
                                String workUnit,
                                int maxPapers,
                                boolean available,
                                List<String[]> keywords) {
        long userId = createUser(email);
        jdbcHelper.inTransaction(connection -> {
            try (PreparedStatement role = connection.prepareStatement(
                    "insert into user_roles (user_id, role) values (?, 'REVIEWER')")) {
                role.setLong(1, userId);
                role.executeUpdate();
            }
            try (PreparedStatement profile = connection.prepareStatement(
                    "insert into user_profiles (user_id, real_name, work_unit) values (?, ?, ?)")) {
                profile.setLong(1, userId);
                profile.setString(2, name);
                profile.setString(3, workUnit);
                profile.executeUpdate();
            }
            try (PreparedStatement reviewer = connection.prepareStatement(
                    "insert into reviewer_profiles (user_id, max_papers, available) " +
                            "values (?, ?, ?)")) {
                reviewer.setLong(1, userId);
                reviewer.setInt(2, maxPapers);
                reviewer.setBoolean(3, available);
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

    private CreateRoundRequest roundRequest(int required) {
        CreateRoundRequest request = new CreateRoundRequest();
        request.setRequiredReviewers(required);
        return request;
    }

    private AssignReviewerRequest assignRequest(long reviewerId) {
        AssignReviewerRequest request = new AssignReviewerRequest();
        request.setReviewerId(reviewerId);
        return request;
    }

    private AdminCandidateItem findCandidate(AdminReviewRoundResponse round, long reviewerId) {
        return round.getCandidates().stream()
                .filter(item -> item.getReviewerId() == reviewerId)
                .findFirst()
                .orElseThrow();
    }

    private AdminAssignmentItem findAssignment(AdminReviewRoundResponse round, long reviewerId) {
        return round.getAssignments().stream()
                .filter(item -> item.getReviewerEmail().equals(emailOf(reviewerId)))
                .findFirst()
                .orElse(null);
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

    private int alertCount(long paperId, String alertType) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select count(*) from admin_alerts " +
                            "where related_paper_id = ? and alert_type = ?")) {
                statement.setLong(1, paperId);
                statement.setString(2, alertType);
                try (ResultSet resultSet = statement.executeQuery()) {
                    resultSet.next();
                    return resultSet.getInt(1);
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

    private List<String[]> keywords3() {
        return List.of(
                new String[]{"数据库", "Database"},
                new String[]{"事务", "Transaction"},
                new String[]{"索引", "Index"}
        );
    }

    private MockMultipartFile pdf(String name) {
        return new MockMultipartFile(
                "file", name, "application/pdf", "hello".getBytes(StandardCharsets.UTF_8));
    }

    private PaperSaveRequest fullRequest() {
        PaperSaveRequest request = new PaperSaveRequest();
        request.setTypeCode("RESEARCH");
        request.setTitleZh("分配测试论文");
        request.setTitleEn("Assignment Test Paper");
        request.setAbstractZh("中文摘要");
        request.setAbstractEn("English abstract");

        PaperSaveRequest.Author author = new PaperSaveRequest.Author();
        author.setName("张三");
        author.setNamePinyin("Zhang San");
        author.setEmail(paperAuthorEmail);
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
