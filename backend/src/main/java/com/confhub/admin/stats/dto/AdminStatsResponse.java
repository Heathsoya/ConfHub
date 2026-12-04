package com.confhub.admin.stats.dto;

import java.util.List;

/**
 * 管理端统计看板数据。
 */
public class AdminStatsResponse {

    private List<AdminTrendItem> submissionTrend;
    private AdminDecisionStats decisionStats;
    private List<AdminReviewerLoadItem> reviewerLoad;

    public List<AdminTrendItem> getSubmissionTrend() {
        return submissionTrend;
    }

    public void setSubmissionTrend(List<AdminTrendItem> submissionTrend) {
        this.submissionTrend = submissionTrend;
    }

    public AdminDecisionStats getDecisionStats() {
        return decisionStats;
    }

    public void setDecisionStats(AdminDecisionStats decisionStats) {
        this.decisionStats = decisionStats;
    }

    public List<AdminReviewerLoadItem> getReviewerLoad() {
        return reviewerLoad;
    }

    public void setReviewerLoad(List<AdminReviewerLoadItem> reviewerLoad) {
        this.reviewerLoad = reviewerLoad;
    }
}
