package com.confhub.review.service;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.notification.service.NotificationService;
import com.confhub.paper.dao.PaperDao;
import com.confhub.paper.dao.PaperStatusHistoryDao;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.model.Paper;
import com.confhub.paper.service.PaperService;
import com.confhub.review.dao.ReviewAssignmentDao;
import com.confhub.review.dao.ReviewDao;
import com.confhub.review.dao.ReviewRoundDao;
import com.confhub.review.dto.ReviewAssignmentDetailResponse;
import com.confhub.review.dto.ReviewResponse;
import com.confhub.review.dto.ReviewSubmitRequest;
import com.confhub.review.dto.ReviewWorkbenchItem;
import com.confhub.review.model.Review;
import com.confhub.review.model.ReviewAssignment;
import com.confhub.review.model.ReviewRound;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ReviewService {

    private static final String ASSIGNED = "ASSIGNED";
    private static final String SUBMITTED = "SUBMITTED";
    private static final String ROUND_PUBLISHED = "PUBLISHED";
    private static final String PAPER_UNDER_REVIEW = "UNDER_REVIEW";
    private static final String PAPER_REVIEW_RETURNED = "REVIEW_RETURNED";

    private static final Set<String> TOPIC_CONFORMITY =
            Set.of("MATCH_WELL", "MATCH_FAIR", "MATCH_POOR");
    private static final Set<String> TOPIC_COVERAGE =
            Set.of("COMPREHENSIVE", "IMPORTANT_MISSING", "PARTS_OVERSTRESSED");
    private static final Set<String> INNOVATION =
            Set.of("HIGHLY", "SUFFICIENTLY", "SLIGHTLY", "NOT_NOVEL");
    private static final Set<String> INTEGRALITY =
            Set.of("POOR", "FAIR", "GOOD", "OUTSTANDING");
    private static final Set<String> LITERARY =
            Set.of("TOTALLY_ACCESSIBLE", "MOSTLY_ACCESSIBLE",
                    "PARTIALLY_ACCESSIBLE", "INACCESSIBLE");
    private static final Set<String> TECHNICAL_DEPTH =
            Set.of("SUPERFICIAL", "NON_SPECIALIST",
                    "GENERALLY_KNOWLEDGEABLE", "EXPERT_ONLY");
    private static final Set<String> PRESENTATION_ENGLISH =
            Set.of("SATISFACTORY", "NEEDS_IMPROVEMENT", "POOR");
    private static final Set<String> OVERALL_ORGANIZATION =
            Set.of("SATISFACTORY", "COULD_BE_IMPROVED", "POOR");
    private static final Set<String> RECOMMENDATION =
            Set.of("STRONGLY_ACCEPT", "ACCEPT", "WEAKLY_ACCEPT",
                    "STRONGLY_REJECT", "REJECT", "WEAKLY_REJECT");
    private static final Set<String> ACCEPT =
            Set.of("STRONGLY_ACCEPT", "ACCEPT", "WEAKLY_ACCEPT");
    private static final Set<String> REJECT =
            Set.of("STRONGLY_REJECT", "REJECT", "WEAKLY_REJECT");

    private final JdbcHelper jdbcHelper;
    private final ReviewAssignmentDao reviewAssignmentDao;
    private final ReviewRoundDao reviewRoundDao;
    private final ReviewDao reviewDao;
    private final PaperDao paperDao;
    private final PaperStatusHistoryDao paperStatusHistoryDao;
    private final PaperService paperService;
    private final NotificationService notificationService;

    public ReviewService(JdbcHelper jdbcHelper,
                         ReviewAssignmentDao reviewAssignmentDao,
                         ReviewRoundDao reviewRoundDao,
                         ReviewDao reviewDao,
                         PaperDao paperDao,
                         PaperStatusHistoryDao paperStatusHistoryDao,
                         PaperService paperService,
                         NotificationService notificationService) {
        this.jdbcHelper = jdbcHelper;
        this.reviewAssignmentDao = reviewAssignmentDao;
        this.reviewRoundDao = reviewRoundDao;
        this.reviewDao = reviewDao;
        this.paperDao = paperDao;
        this.paperStatusHistoryDao = paperStatusHistoryDao;
        this.paperService = paperService;
        this.notificationService = notificationService;
    }

    public List<ReviewWorkbenchItem> workbench(long reviewerId) {
        return jdbcHelper.withConnection(
                connection -> reviewAssignmentDao.findWorkbench(connection, reviewerId));
    }

    public ReviewAssignmentDetailResponse getAssignment(long reviewerId, long assignmentId) {
        ReviewAssignment assignment = jdbcHelper.withConnection(connection ->
                reviewAssignmentDao.findByIdAndReviewer(connection, assignmentId, reviewerId)
                        .orElseThrow(() -> new BusinessException(403, "无权查看该评审任务")));

        PaperDetailResponse paper = paperService.getDetailForReviewer(
                reviewerId, assignment.getPaperId());
        ReviewResponse review = jdbcHelper.withConnection(connection ->
                reviewDao.findByAssignment(connection, assignmentId)
                        .map(ReviewResponse::from)
                        .orElse(null));

        ReviewAssignmentDetailResponse response = new ReviewAssignmentDetailResponse();
        response.setAssignmentId(assignment.getId());
        response.setAssignmentStatus(assignment.getStatus());
        response.setAssignedAt(assignment.getAssignedAt());
        response.setRoundId(assignment.getRoundId());
        response.setRoundNo(assignment.getRoundNo());
        response.setPaper(paper);
        response.setReview(review);
        return response;
    }

    public ReviewResponse submitReview(long reviewerId,
                                       long assignmentId,
                                       ReviewSubmitRequest request) {
        Review saved = jdbcHelper.inTransaction(connection -> {
            ReviewAssignment assignment = reviewAssignmentDao
                    .findByIdAndReviewer(connection, assignmentId, reviewerId)
                    .orElseThrow(() -> new BusinessException(403, "无权提交该评审"));

            // 锁轮次，串行化“最后一份评审”的判断，避免两个专家同时提交时都漏掉状态更新
            ReviewRound round = reviewRoundDao.findByIdForUpdate(connection, assignment.getRoundId())
                    .orElseThrow(() -> new BusinessException(409, "评审轮次不存在"));
            if (!ROUND_PUBLISHED.equals(round.getStatus())) {
                throw new BusinessException(409, "评审轮次未发布或已结束");
            }

            // 拿到轮次锁后重新读分配状态，防止并发重复提交
            assignment = reviewAssignmentDao
                    .findByIdAndReviewer(connection, assignmentId, reviewerId)
                    .orElseThrow(() -> new BusinessException(403, "无权提交该评审"));
            if (!ASSIGNED.equals(assignment.getStatus())) {
                throw new BusinessException(409, "该评审已提交");
            }

            Paper paper = paperDao.findById(connection, assignment.getPaperId())
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            if (!PAPER_UNDER_REVIEW.equals(paper.getStatus())) {
                throw new BusinessException(409, "论文不在送审中");
            }

            // 权限和状态检查通过后再校验表单，避免越权请求先看到校验错误
            Review review = buildReview(assignmentId, request);
            long reviewId = reviewDao.insert(connection, review);
            review.setId(reviewId);

            int updated = reviewAssignmentDao.updateStatus(
                    connection, assignmentId, reviewerId, ASSIGNED, SUBMITTED);
            if (updated == 0) {
                throw new BusinessException(409, "该评审已提交");
            }

            notificationService.notifyAdmins(connection,
                    NotificationService.REVIEW_SUBMITTED,
                    "评审意见已提交",
                    "论文 " + paper.getPaperNo() + " 收到一份评审意见。",
                    NotificationService.RELATED_PAPER, paper.getId());

            int pending = reviewAssignmentDao.countNotSubmitted(connection, assignment.getRoundId());
            if (pending == 0) {
                if (reviewRoundDao.complete(connection, assignment.getRoundId()) == 0) {
                    throw new BusinessException(409, "评审轮次状态已变化");
                }
                if (paperDao.updateStatusForReview(connection, assignment.getPaperId(),
                        PAPER_UNDER_REVIEW, PAPER_REVIEW_RETURNED) == 0) {
                    throw new BusinessException(409, "论文状态已变化");
                }
                paperStatusHistoryDao.insert(connection, assignment.getPaperId(),
                        PAPER_UNDER_REVIEW, PAPER_REVIEW_RETURNED, reviewerId, "全部评审已提交");
                notificationService.notify(connection, paper.getSubmitterId(),
                        NotificationService.REVIEW_RETURNED,
                        "评审意见已返回",
                        "论文 " + paper.getPaperNo() + " 的全部评审意见已返回，请等待录用决定。",
                        NotificationService.RELATED_PAPER, paper.getId());
                notificationService.notifyAdmins(connection,
                        NotificationService.REVIEW_RETURNED,
                        "论文评审已返回",
                        "论文 " + paper.getPaperNo() + " 的评审意见已全部返回，请做出决定。",
                        NotificationService.RELATED_PAPER, paper.getId());
            }

            return reviewDao.findByAssignment(connection, assignmentId).orElse(review);
        });

        return ReviewResponse.from(saved);
    }

    private Review buildReview(long assignmentId, ReviewSubmitRequest request) {
        if (request == null) {
            throw new BusinessException(400, "评审内容不能为空");
        }

        String topicConformity = requireEnum(
                "主题匹配度", request.getTopicConformity(), TOPIC_CONFORMITY);
        String topicCoverage = requireEnum(
                "主题覆盖度", request.getTopicCoverage(), TOPIC_COVERAGE);
        String innovation = requireEnum(
                "创新性", request.getInnovation(), INNOVATION);
        String integrality = requireEnum(
                "完整性", request.getIntegrality(), INTEGRALITY);
        String literaryPresentation = requireEnum(
                "文字表达", request.getLiteraryPresentation(), LITERARY);
        String technicalDepth = requireEnum(
                "技术深度", request.getTechnicalDepth(), TECHNICAL_DEPTH);
        String presentationEnglish = requireEnum(
                "表达与英文", request.getPresentationEnglish(), PRESENTATION_ENGLISH);
        String overallOrganization = requireEnum(
                "整体组织", request.getOverallOrganization(), OVERALL_ORGANIZATION);
        String recommendation = requireEnum(
                "录用建议", request.getRecommendation(), RECOMMENDATION);
        String comments = requireText("总体意见", request.getComments());
        String detailedComments = trimToNull(request.getDetailedComments());

        boolean detailQuality = Boolean.TRUE.equals(request.getDetailQuality());
        boolean detailMajorRewrite = Boolean.TRUE.equals(request.getDetailMajorRewrite());
        boolean detailWrongTopic = Boolean.TRUE.equals(request.getDetailWrongTopic());

        if (ACCEPT.contains(recommendation)
                && (detailQuality || detailMajorRewrite || detailWrongTopic)) {
            throw new BusinessException(400, "录用建议不能选择拒稿原因");
        }
        if (REJECT.contains(recommendation)) {
            if (detailedComments == null) {
                throw new BusinessException(400, "拒稿必须填写详细意见");
            }
            if (!detailQuality && !detailMajorRewrite && !detailWrongTopic) {
                throw new BusinessException(400, "拒稿必须至少选择一个拒稿原因");
            }
        }

        Review review = new Review();
        review.setAssignmentId(assignmentId);
        review.setTopicConformity(topicConformity);
        review.setTopicCoverage(topicCoverage);
        review.setInnovation(innovation);
        review.setIntegrality(integrality);
        review.setLiteraryPresentation(literaryPresentation);
        review.setTechnicalDepth(technicalDepth);
        review.setPresentationEnglish(presentationEnglish);
        review.setOverallOrganization(overallOrganization);
        review.setRecommendation(recommendation);
        review.setComments(comments);
        review.setDetailQuality(detailQuality);
        review.setDetailMajorRewrite(detailMajorRewrite);
        review.setDetailWrongTopic(detailWrongTopic);
        review.setDetailedComments(detailedComments);
        return review;
    }

    private String requireEnum(String label, String value, Set<String> allowed) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(400, label + "不能为空");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normalized)) {
            throw new BusinessException(400, label + "取值不合法");
        }
        return normalized;
    }

    private String requireText(String label, String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw new BusinessException(400, label + "不能为空");
        }
        return trimmed;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
