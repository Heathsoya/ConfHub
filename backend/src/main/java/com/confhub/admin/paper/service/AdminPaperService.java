package com.confhub.admin.paper.service;

import com.confhub.admin.paper.dao.AdminPaperDao;
import com.confhub.admin.paper.dto.AdminPaperDetailResponse;
import com.confhub.admin.paper.dto.AdminPaperListItem;
import com.confhub.admin.paper.dto.AdminPaperMeta;
import com.confhub.admin.paper.dto.DecisionRequest;
import com.confhub.common.api.PageResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.paper.dao.PaperDao;
import com.confhub.paper.dao.PaperStatusHistoryDao;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.model.Paper;
import com.confhub.paper.service.PaperService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AdminPaperService {

    private static final String STATUS_REVIEW_RETURNED = "REVIEW_RETURNED";
    private static final Set<String> DECISIONS = Set.of("ACCEPTED", "REJECTED");

    private final JdbcHelper jdbcHelper;
    private final AdminPaperDao adminPaperDao;
    private final PaperDao paperDao;
    private final PaperStatusHistoryDao paperStatusHistoryDao;
    private final PaperService paperService;

    public AdminPaperService(JdbcHelper jdbcHelper,
                             AdminPaperDao adminPaperDao,
                             PaperDao paperDao,
                             PaperStatusHistoryDao paperStatusHistoryDao,
                             PaperService paperService) {
        this.jdbcHelper = jdbcHelper;
        this.adminPaperDao = adminPaperDao;
        this.paperDao = paperDao;
        this.paperStatusHistoryDao = paperStatusHistoryDao;
        this.paperService = paperService;
    }

    public PageResponse<AdminPaperListItem> list(String query,
                                                 String status,
                                                 String type,
                                                 int page,
                                                 int size) {
        validatePage(page, size);
        int offset = (page - 1) * size;
        return jdbcHelper.withConnection(connection -> {
            long total = adminPaperDao.count(connection, query, status, type);
            List<AdminPaperListItem> items = adminPaperDao.findPage(
                    connection, query, status, type, size, offset);
            return PageResponse.of(items, total, page, size);
        });
    }

    public AdminPaperDetailResponse detail(long paperId) {
        PaperDetailResponse paper = paperService.getDetailForAdmin(paperId);
        return jdbcHelper.withConnection(connection -> {
            AdminPaperMeta meta = adminPaperDao.findMeta(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));

            AdminPaperDetailResponse response = new AdminPaperDetailResponse();
            response.setPaper(paper);
            response.setSubmitterEmail(meta.getSubmitterEmail());
            response.setSubmitterName(meta.getSubmitterName());
            response.setDecision(meta.getDecision());
            response.setDecisionComment(meta.getDecisionComment());
            response.setDecidedAt(meta.getDecidedAt());
            response.setFinalFileName(meta.getFinalFileName());
            response.setFinalSubmittedAt(meta.getFinalSubmittedAt());
            response.setRound(adminPaperDao.findLatestRound(connection, paperId).orElse(null));
            response.setAssignments(adminPaperDao.findAssignments(connection, paperId));
            response.setReviews(adminPaperDao.findReviews(connection, paperId));
            return response;
        });
    }

    public AdminPaperDetailResponse decide(long adminId, long paperId, DecisionRequest request) {
        if (request == null || request.getDecision() == null || request.getDecision().isBlank()) {
            throw new BusinessException(400, "录用决定不能为空");
        }
        String decision = request.getDecision().trim().toUpperCase(Locale.ROOT);
        if (!DECISIONS.contains(decision)) {
            throw new BusinessException(400, "录用决定只能是 ACCEPTED 或 REJECTED");
        }
        String comment = trimToNull(request.getComment());
        if ("REJECTED".equals(decision) && comment == null) {
            throw new BusinessException(400, "未录用必须填写决定意见");
        }

        jdbcHelper.inTransaction(connection -> {
            Paper paper = paperDao.findById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            if (!STATUS_REVIEW_RETURNED.equals(paper.getStatus())) {
                throw new BusinessException(409, "只有评审意见已返回的论文可以决定");
            }
            if (adminPaperDao.updateDecision(
                    connection, paperId, decision, comment, adminId, STATUS_REVIEW_RETURNED) == 0) {
                throw new BusinessException(409, "论文状态已变化，请刷新后重试");
            }
            paperStatusHistoryDao.insert(
                    connection,
                    paperId,
                    STATUS_REVIEW_RETURNED,
                    decision,
                    adminId,
                    "管理员决定：" + ("ACCEPTED".equals(decision) ? "录用" : "未录用"));
            return null;
        });

        return detail(paperId);
    }

    private void validatePage(int page, int size) {
        if (page < 1) {
            throw new BusinessException(400, "页码必须大于 0");
        }
        if (size < 1 || size > 100) {
            throw new BusinessException(400, "每页数量应为 1-100");
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
