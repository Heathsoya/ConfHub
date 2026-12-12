package com.confhub.admin.paper.service;

import com.confhub.admin.paper.dao.AdminReviewPlanDao;
import com.confhub.admin.paper.dto.AdminAssignmentItem;
import com.confhub.admin.paper.dto.AdminCandidateItem;
import com.confhub.admin.paper.dto.AdminReviewRoundResponse;
import com.confhub.admin.paper.dto.AssignReviewerRequest;
import com.confhub.admin.paper.dto.CreateRoundRequest;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.notification.service.NotificationService;
import com.confhub.paper.dao.PaperDao;
import com.confhub.paper.dao.PaperStatusHistoryDao;
import com.confhub.paper.model.Paper;
import com.confhub.review.dao.ReviewRoundDao;
import com.confhub.review.model.ReviewRound;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class AdminReviewPlanService {

    private static final String ROUND_DRAFT = "DRAFT";
    private static final String PAPER_SUBMITTED = "SUBMITTED";
    private static final String PAPER_UNDER_REVIEW = "UNDER_REVIEW";
    private static final String ALERT_TYPE = "REVIEWER_SHORTAGE";
    private static final int DEFAULT_REQUIRED = 2;

    private final JdbcHelper jdbcHelper;
    private final PaperDao paperDao;
    private final PaperStatusHistoryDao paperStatusHistoryDao;
    private final ReviewRoundDao reviewRoundDao;
    private final AdminReviewPlanDao adminReviewPlanDao;
    private final NotificationService notificationService;

    public AdminReviewPlanService(JdbcHelper jdbcHelper,
                                  PaperDao paperDao,
                                  PaperStatusHistoryDao paperStatusHistoryDao,
                                  ReviewRoundDao reviewRoundDao,
                                  AdminReviewPlanDao adminReviewPlanDao,
                                  NotificationService notificationService) {
        this.jdbcHelper = jdbcHelper;
        this.paperDao = paperDao;
        this.paperStatusHistoryDao = paperStatusHistoryDao;
        this.reviewRoundDao = reviewRoundDao;
        this.adminReviewPlanDao = adminReviewPlanDao;
        this.notificationService = notificationService;
    }

    public AdminReviewRoundResponse createRound(long paperId, CreateRoundRequest request) {
        int required = request == null || request.getRequiredReviewers() == null
                ? DEFAULT_REQUIRED : request.getRequiredReviewers();
        if (required < 1 || required > 5) {
            throw new BusinessException(400, "目标评审专家数应为 1-5");
        }

        long roundId = jdbcHelper.inTransaction(connection -> {
            Paper paper = paperDao.findById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            requireSubmitted(paper);

            var existing = reviewRoundDao.findLatestByPaper(connection, paperId);
            if (existing.isPresent()) {
                ReviewRound round = existing.get();
                if (ROUND_DRAFT.equals(round.getStatus())) {
                    reviewRoundDao.updateRequiredReviewers(connection, round.getId(), required);
                    return round.getId();
                }
                // 已完成一轮且作者已重新提交：允许创建下一轮，轮次号递增
                if (!"COMPLETED".equals(round.getStatus())) {
                    throw new BusinessException(409, "该论文已有进行中的评审方案");
                }
                return reviewRoundDao.createDraft(
                        connection, paperId, round.getRoundNo() + 1, required);
            }
            return reviewRoundDao.createDraft(connection, paperId, 1, required);
        });

        return getRound(paperId, roundId);
    }

    public AdminReviewRoundResponse getRound(long paperId, long roundId) {
        return jdbcHelper.withConnection(connection -> {
            ReviewRound round = reviewRoundDao.findByPaperAndId(connection, paperId, roundId)
                    .orElseThrow(() -> new BusinessException(404, "评审方案不存在"));
            Paper paper = paperDao.findById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            List<AdminAssignmentItem> assignments = adminReviewPlanDao.findAssignments(connection, roundId);
            Set<Long> assigned = adminReviewPlanDao.findAssignedReviewers(connection, roundId);
            List<AdminCandidateItem> candidates = adminReviewPlanDao.findCandidates(connection, paperId);
            for (AdminCandidateItem candidate : candidates) {
                fillCandidate(candidate, assigned.contains(candidate.getReviewerId()));
            }
            candidates.sort(candidateComparator());
            return buildResponse(paper, round, assignments, candidates);
        });
    }

    public AdminReviewRoundResponse autoAssign(long adminId, long paperId, long roundId) {
        jdbcHelper.inTransaction(connection -> {
            ReviewRound round = requireDraftRoundForUpdate(connection, paperId, roundId);
            Paper paper = paperDao.findById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            requireSubmitted(paper);

            int existing = adminReviewPlanDao.countAssignments(connection, roundId);
            int needed = round.getRequiredReviewers() - existing;
            if (needed <= 0) {
                return null;
            }

            Set<Long> assigned = adminReviewPlanDao.findAssignedReviewers(connection, roundId);
            List<AdminCandidateItem> candidates = adminReviewPlanDao.findCandidates(connection, paperId);
            for (AdminCandidateItem candidate : candidates) {
                fillCandidate(candidate, assigned.contains(candidate.getReviewerId()));
            }
            candidates.sort(candidateComparator());

            int selected = 0;
            for (AdminCandidateItem candidate : candidates) {
                if (selected >= needed) {
                    break;
                }
                if (!candidate.isEligible()) {
                    continue;
                }
                adminReviewPlanDao.insertAssignment(
                        connection, roundId, candidate.getReviewerId(), adminId, true);
                notificationService.notify(connection, candidate.getReviewerId(),
                        NotificationService.REVIEW_ASSIGNED,
                        "新的评审任务",
                        "论文 " + paper.getPaperNo() + " 已分配给您评审，方案发布后可查看。",
                        NotificationService.RELATED_PAPER, paperId);
                selected++;
            }

            if (selected < needed) {
                createShortageAlert(connection, paper, round);
            }
            return null;
        });

        return getRound(paperId, roundId);
    }

    public AdminReviewRoundResponse addAssignment(long adminId,
                                                  long paperId,
                                                  long roundId,
                                                  AssignReviewerRequest request) {
        if (request == null || request.getReviewerId() == null) {
            throw new BusinessException(400, "评审专家不能为空");
        }
        long reviewerId = request.getReviewerId();

        jdbcHelper.inTransaction(connection -> {
            requireDraftRoundForUpdate(connection, paperId, roundId);
            Paper paper = paperDao.findById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            requireSubmitted(paper);

            AdminCandidateItem candidate = adminReviewPlanDao.findCandidate(
                            connection, paperId, reviewerId)
                    .orElseThrow(() -> new BusinessException(400, "评审专家不存在或不可用"));

            Set<Long> assigned = adminReviewPlanDao.findAssignedReviewers(connection, roundId);
            if (assigned.contains(reviewerId)) {
                throw new BusinessException(409, "该专家已分配");
            }
            fillCandidate(candidate, false);
            if (candidate.isDeclaredConflict()
                    || candidate.isAuthorEmailConflict()
                    || candidate.isSubmitterEmailConflict()) {
                throw new BusinessException(400, "该专家与论文存在利益冲突");
            }
            if (candidate.getCurrentLoad() >= candidate.getMaxPapers()) {
                throw new BusinessException(409, "该专家负载已满");
            }

            adminReviewPlanDao.insertAssignment(connection, roundId, reviewerId, adminId, false);
            notificationService.notify(connection, reviewerId,
                    NotificationService.REVIEW_ASSIGNED,
                    "新的评审任务",
                    "论文 " + paper.getPaperNo() + " 已分配给您评审，方案发布后可查看。",
                    NotificationService.RELATED_PAPER, paperId);
            return null;
        });

        return getRound(paperId, roundId);
    }

    public AdminReviewRoundResponse removeAssignment(long paperId,
                                                     long roundId,
                                                     long assignmentId) {
        jdbcHelper.inTransaction(connection -> {
            requireDraftRoundForUpdate(connection, paperId, roundId);
            if (adminReviewPlanDao.deleteAssignment(connection, roundId, assignmentId) == 0) {
                throw new BusinessException(404, "评审分配不存在");
            }
            return null;
        });
        return getRound(paperId, roundId);
    }

    public AdminReviewRoundResponse publish(long adminId, long paperId, long roundId) {
        jdbcHelper.inTransaction(connection -> {
            ReviewRound round = requireDraftRoundForUpdate(connection, paperId, roundId);
            Paper paper = paperDao.findById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            requireSubmitted(paper);

            int assignedCount = adminReviewPlanDao.countAssignments(connection, roundId);
            if (assignedCount == 0) {
                throw new BusinessException(400, "至少需要分配一位评审专家");
            }
            if (assignedCount < round.getRequiredReviewers()) {
                createShortageAlert(connection, paper, round);
            }

            if (reviewRoundDao.publish(connection, roundId, adminId) == 0) {
                throw new BusinessException(409, "评审方案状态已变化");
            }
            if (paperDao.updateStatusForReview(
                    connection, paperId, PAPER_SUBMITTED, PAPER_UNDER_REVIEW) == 0) {
                throw new BusinessException(409, "论文状态已变化");
            }
            paperStatusHistoryDao.insert(
                    connection, paperId, PAPER_SUBMITTED, PAPER_UNDER_REVIEW,
                    adminId, "发布评审方案");
            for (Long reviewerId : adminReviewPlanDao.findAssignedReviewers(connection, roundId)) {
                notificationService.notify(connection, reviewerId,
                        NotificationService.ROUND_PUBLISHED,
                        "评审方案已发布",
                        "论文 " + paper.getPaperNo() + " 的评审方案已发布，请及时提交评审。",
                        NotificationService.RELATED_PAPER, paperId);
            }
            return null;
        });

        return getRound(paperId, roundId);
    }

    private AdminReviewRoundResponse buildResponse(Paper paper,
                                                   ReviewRound round,
                                                   List<AdminAssignmentItem> assignments,
                                                   List<AdminCandidateItem> candidates) {
        AdminReviewRoundResponse response = new AdminReviewRoundResponse();
        response.setPaperId(paper.getId());
        response.setPaperNo(paper.getPaperNo());
        response.setPaperTitle(titleOf(paper));
        response.setRoundId(round.getId());
        response.setRoundNo(round.getRoundNo());
        response.setStatus(round.getStatus());
        response.setRequiredReviewers(round.getRequiredReviewers());
        response.setPublishedAt(round.getPublishedAt());
        response.setAssignments(assignments);
        response.setCandidates(candidates);

        List<String> warnings = new ArrayList<>();
        int assignedCount = assignments.size();
        int required = round.getRequiredReviewers();
        if (assignedCount < required) {
            warnings.add("还缺 " + (required - assignedCount) + " 位评审专家");
        }
        if (assignedCount > required) {
            warnings.add("已分配人数超过目标 " + required + " 位");
        }
        if (round.getStatus().equals(ROUND_DRAFT)
                && !paper.getStatus().equals(PAPER_SUBMITTED)) {
            warnings.add("论文当前不是已提交状态，不能发布评审方案");
        }
        if (round.getStatus().equals(ROUND_DRAFT)
                && candidates.stream().noneMatch(AdminCandidateItem::isEligible)) {
            warnings.add("当前没有可用候选专家");
        }
        response.setWarnings(warnings);
        return response;
    }

    private void fillCandidate(AdminCandidateItem candidate, boolean assigned) {
        candidate.setAssigned(assigned);
        boolean authorConflict = candidate.isAuthorEmailConflict();
        boolean submitterConflict = candidate.isSubmitterEmailConflict();
        boolean declaredConflict = candidate.isDeclaredConflict();
        boolean loadFull = candidate.getCurrentLoad() >= candidate.getMaxPapers();
        candidate.setEligible(!assigned && !authorConflict && !submitterConflict
                && !declaredConflict && !loadFull);

        if (assigned) {
            candidate.setReason("已分配");
        } else if (declaredConflict) {
            candidate.setReason("已声明利益冲突");
        } else if (authorConflict) {
            candidate.setReason("与作者邮箱冲突");
        } else if (submitterConflict) {
            candidate.setReason("与投稿人邮箱冲突");
        } else if (loadFull) {
            candidate.setReason("负载已满");
        } else {
            candidate.setReason("");
        }
        candidate.setScore(score(candidate));
    }

    /**
     * 评分：研究方向 60 + 竞标 20 + 负载 20。
     * 未竞标按 NEUTRAL 处理；声明冲突已在 eligible 阶段硬排除。
     */
    private double score(AdminCandidateItem candidate) {
        double keywordScore = Math.min(candidate.getKeywordMatches(), 3) / 3.0 * 60;
        double bidScore = bidScore(candidate.getBidPreference());
        double loadScore = candidate.getMaxPapers() > 0
                ? Math.max(0, candidate.getMaxPapers() - candidate.getCurrentLoad())
                * 20.0 / candidate.getMaxPapers()
                : 0;
        candidate.setKeywordScore(round(keywordScore));
        candidate.setBidScore(round(bidScore));
        candidate.setLoadScore(round(loadScore));
        return round(keywordScore + bidScore + loadScore);
    }

    private double bidScore(String preference) {
        if ("EAGER".equals(preference)) {
            return 20;
        }
        if ("WILLING".equals(preference)) {
            return 15;
        }
        if ("RELUCTANT".equals(preference)) {
            return 0;
        }
        return 10; // NEUTRAL 或未竞标
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private Comparator<AdminCandidateItem> candidateComparator() {
        return Comparator
                .comparing(AdminCandidateItem::isEligible).reversed()
                .thenComparing(Comparator.comparingDouble(AdminCandidateItem::getScore).reversed())
                .thenComparingInt(AdminCandidateItem::getCurrentLoad)
                .thenComparingLong(AdminCandidateItem::getReviewerId);
    }

    private ReviewRound requireDraftRoundForUpdate(Connection connection,
                                                   long paperId,
                                                   long roundId) throws SQLException {
        ReviewRound round = reviewRoundDao.findByIdForUpdate(connection, roundId)
                .orElseThrow(() -> new BusinessException(404, "评审方案不存在"));
        if (round.getPaperId() != paperId) {
            throw new BusinessException(404, "评审方案不存在");
        }
        if (!ROUND_DRAFT.equals(round.getStatus())) {
            throw new BusinessException(409, "评审方案已发布，不能修改");
        }
        return round;
    }

    private void requireSubmitted(Paper paper) {
        if (!PAPER_SUBMITTED.equals(paper.getStatus())) {
            throw new BusinessException(409, "论文不是已提交状态，不能创建/修改评审方案");
        }
    }

    private void createShortageAlert(Connection connection, Paper paper, ReviewRound round)
            throws SQLException {
        if (adminReviewPlanDao.hasUnreadAlert(connection, paper.getId(), ALERT_TYPE)) {
            return;
        }
        int assigned = adminReviewPlanDao.countAssignments(connection, round.getId());
        String title = "评审专家不足：" + paper.getPaperNo();
        String content = "论文「" + titleOf(paper) + "」目标 " + round.getRequiredReviewers()
                + " 位评审专家，当前 " + assigned + " 位，请补充分配。";
        adminReviewPlanDao.insertAlert(connection, paper.getId(), ALERT_TYPE, title, content);
    }

    private String titleOf(Paper paper) {
        if (paper.getTitleZh() != null && !paper.getTitleZh().isBlank()) {
            return paper.getTitleZh();
        }
        if (paper.getTitleEn() != null && !paper.getTitleEn().isBlank()) {
            return paper.getTitleEn();
        }
        return paper.getPaperNo();
    }
}
