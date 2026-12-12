package com.confhub.admin.assignment.service;

import com.confhub.admin.assignment.dao.AutoAssignmentPolicyDao;
import com.confhub.admin.assignment.dto.AssignmentPolicyRequest;
import com.confhub.admin.assignment.dto.AutoAssignmentRunResult;
import com.confhub.admin.assignment.model.AutoAssignmentPolicy;
import com.confhub.admin.paper.dto.AdminReviewRoundResponse;
import com.confhub.admin.paper.dto.CreateRoundRequest;
import com.confhub.admin.paper.service.AdminReviewPlanService;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.paper.dao.PaperDao;
import com.confhub.review.dao.ReviewRoundDao;
import com.confhub.review.model.ReviewRound;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class AutoAssignmentService {

    private static final Logger log = LoggerFactory.getLogger(AutoAssignmentService.class);
    private static final String PAPER_SUBMITTED = "SUBMITTED";
    private static final String ROUND_DRAFT = "DRAFT";
    private static final String ROUND_PUBLISHED = "PUBLISHED";
    private static final String ROUND_COMPLETED = "COMPLETED";

    private final JdbcHelper jdbcHelper;
    private final AutoAssignmentPolicyDao policyDao;
    private final PaperDao paperDao;
    private final ReviewRoundDao reviewRoundDao;
    private final AdminReviewPlanService adminReviewPlanService;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public AutoAssignmentService(JdbcHelper jdbcHelper,
                                 AutoAssignmentPolicyDao policyDao,
                                 PaperDao paperDao,
                                 ReviewRoundDao reviewRoundDao,
                                 AdminReviewPlanService adminReviewPlanService) {
        this.jdbcHelper = jdbcHelper;
        this.policyDao = policyDao;
        this.paperDao = paperDao;
        this.reviewRoundDao = reviewRoundDao;
        this.adminReviewPlanService = adminReviewPlanService;
    }

    public AutoAssignmentPolicy getPolicy() {
        return jdbcHelper.withConnection(connection -> policyDao.find(connection)
                .orElseThrow(() -> new BusinessException(500, "自动分配策略缺失")));
    }

    public AutoAssignmentPolicy updatePolicy(long adminId, AssignmentPolicyRequest request) {
        if (request == null) {
            throw new BusinessException(400, "策略不能为空");
        }
        int interval = request.getIntervalMinutes() == null ? 30 : request.getIntervalMinutes();
        int required = request.getRequiredReviewers() == null ? 2 : request.getRequiredReviewers();
        if (interval < 1 || interval > 10080) {
            throw new BusinessException(400, "扫描间隔应为 1-10080 分钟");
        }
        if (required < 1 || required > 5) {
            throw new BusinessException(400, "目标评审人数应为 1-5");
        }

        jdbcHelper.inTransaction(connection -> {
            policyDao.update(connection,
                    Boolean.TRUE.equals(request.getEnabled()),
                    interval,
                    required,
                    Boolean.TRUE.equals(request.getAutoPublish()),
                    adminId);
            return null;
        });
        return getPolicy();
    }

    /**
     * 管理端“立即执行”：不受 enabled 和间隔限制。
     */
    public AutoAssignmentRunResult runNow(long adminId) {
        return execute(adminId);
    }

    /**
     * 定时任务入口：策略关闭或间隔未到时直接跳过。
     */
    public AutoAssignmentRunResult runScheduledIfDue() {
        AutoAssignmentPolicy policy = getPolicy();
        if (!policy.isEnabled()) {
            return null;
        }
        if (!isDue(policy)) {
            return null;
        }
        Long adminId = policy.getUpdatedBy() != null
                ? policy.getUpdatedBy()
                : jdbcHelper.withConnection(policyDao::findFirstAdminId).orElse(null);
        if (adminId == null) {
            log.warn("自动分配已开启，但没有可用的管理员账号");
            return null;
        }
        return execute(adminId);
    }

    @Scheduled(fixedDelayString = "${app.assignment.scan-interval-ms:60000}")
    public void scheduledTick() {
        try {
            AutoAssignmentRunResult result = runScheduledIfDue();
            if (result != null && result.papersScanned() > 0) {
                log.info("定时自动分配完成: scanned={}, rounds={}, assignments={}, published={}, shortages={}",
                        result.papersScanned(), result.roundsCreated(), result.assignmentsCreated(),
                        result.published(), result.shortages());
            }
        } catch (RuntimeException e) {
            log.error("定时自动分配失败", e);
        }
    }

    private boolean isDue(AutoAssignmentPolicy policy) {
        Timestamp last = policy.getLastRunAt();
        if (last == null) {
            return true;
        }
        Duration elapsed = Duration.between(last.toInstant(), Instant.now());
        return elapsed.toMinutes() >= policy.getIntervalMinutes();
    }

    private AutoAssignmentRunResult execute(long adminId) {
        if (!running.compareAndSet(false, true)) {
            return new AutoAssignmentRunResult(0, 0, 0, 0, 0, 0, "自动分配正在执行，请稍后");
        }
        try {
            AutoAssignmentPolicy policy = getPolicy();
            List<Long> paperIds = jdbcHelper.withConnection(connection ->
                    paperDao.findIdsByStatus(connection, PAPER_SUBMITTED));

            int roundsCreated = 0;
            int assignmentsCreated = 0;
            int published = 0;
            int shortages = 0;
            int skipped = 0;
            int processed = 0;

            for (Long paperId : paperIds) {
                try {
                    ReviewRound latest = jdbcHelper.withConnection(connection ->
                            reviewRoundDao.findLatestByPaper(connection, paperId)).orElse(null);
                    if (latest != null && ROUND_PUBLISHED.equals(latest.getStatus())) {
                        skipped++;
                        continue;
                    }

                    AdminReviewRoundResponse round = adminReviewPlanService.createRound(
                            paperId, roundRequest(policy.getRequiredReviewers()));
                    int before = round.getAssignments() == null ? 0 : round.getAssignments().size();
                    AdminReviewRoundResponse assigned = adminReviewPlanService.autoAssign(
                            adminId, paperId, round.getRoundId());
                    int after = assigned.getAssignments() == null
                            ? 0 : assigned.getAssignments().size();

                    assignmentsCreated += Math.max(0, after - before);
                    if (latest == null || ROUND_COMPLETED.equals(latest.getStatus())) {
                        roundsCreated++;
                    }
                    boolean complete = after >= policy.getRequiredReviewers();
                    if (!complete) {
                        shortages++;
                    }
                    if (policy.isAutoPublish() && complete
                            && ROUND_DRAFT.equals(assigned.getStatus())) {
                        adminReviewPlanService.publish(adminId, paperId, round.getRoundId());
                        published++;
                    }
                    processed++;
                } catch (RuntimeException e) {
                    skipped++;
                    log.warn("自动分配论文 {} 失败: {}", paperId, e.getMessage());
                }
            }

            Timestamp now = Timestamp.from(Instant.now());
            jdbcHelper.inTransaction(connection -> {
                policyDao.touchLastRun(connection, now);
                return null;
            });

            String message = processed == 0
                    ? "没有需要自动分配的论文"
                    : "自动分配完成";
            return new AutoAssignmentRunResult(processed, roundsCreated, assignmentsCreated,
                    published, shortages, skipped, message);
        } finally {
            running.set(false);
        }
    }

    private CreateRoundRequest roundRequest(int required) {
        CreateRoundRequest request = new CreateRoundRequest();
        request.setRequiredReviewers(required);
        return request;
    }
}
