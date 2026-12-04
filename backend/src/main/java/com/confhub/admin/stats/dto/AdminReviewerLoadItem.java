package com.confhub.admin.stats.dto;

/**
 * 专家负载排名（窗口函数结果）。
 */
public class AdminReviewerLoadItem {

    private long reviewerId;
    private String reviewerName;
    private String email;
    private long pendingCount;
    private long completedCount;
    private long totalCount;
    private long loadRank;

    public long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public long getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(long pendingCount) {
        this.pendingCount = pendingCount;
    }

    public long getCompletedCount() {
        return completedCount;
    }

    public void setCompletedCount(long completedCount) {
        this.completedCount = completedCount;
    }

    public long getTotalCount() {
        return totalCount;
    }

    public void setTotalCount(long totalCount) {
        this.totalCount = totalCount;
    }

    public long getLoadRank() {
        return loadRank;
    }

    public void setLoadRank(long loadRank) {
        this.loadRank = loadRank;
    }
}
