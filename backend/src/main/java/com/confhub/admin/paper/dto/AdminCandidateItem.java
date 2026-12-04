package com.confhub.admin.paper.dto;

/**
 * 自动分配候选：候选事实 + 当前负载 + 计算分数。
 */
public class AdminCandidateItem {

    private long reviewerId;
    private String reviewerName;
    private String email;
    private String workUnit;
    private int keywordMatches;
    private int currentLoad;
    private int maxPapers;
    private double score;
    private boolean eligible;
    private boolean assigned;
    private boolean sameUnitHint;
    private boolean authorEmailConflict;
    private boolean submitterEmailConflict;
    private String reason;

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

    public String getWorkUnit() {
        return workUnit;
    }

    public void setWorkUnit(String workUnit) {
        this.workUnit = workUnit;
    }

    public int getKeywordMatches() {
        return keywordMatches;
    }

    public void setKeywordMatches(int keywordMatches) {
        this.keywordMatches = keywordMatches;
    }

    public int getCurrentLoad() {
        return currentLoad;
    }

    public void setCurrentLoad(int currentLoad) {
        this.currentLoad = currentLoad;
    }

    public int getMaxPapers() {
        return maxPapers;
    }

    public void setMaxPapers(int maxPapers) {
        this.maxPapers = maxPapers;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    public boolean isAssigned() {
        return assigned;
    }

    public void setAssigned(boolean assigned) {
        this.assigned = assigned;
    }

    public boolean isSameUnitHint() {
        return sameUnitHint;
    }

    public void setSameUnitHint(boolean sameUnitHint) {
        this.sameUnitHint = sameUnitHint;
    }

    public boolean isAuthorEmailConflict() {
        return authorEmailConflict;
    }

    public void setAuthorEmailConflict(boolean authorEmailConflict) {
        this.authorEmailConflict = authorEmailConflict;
    }

    public boolean isSubmitterEmailConflict() {
        return submitterEmailConflict;
    }

    public void setSubmitterEmailConflict(boolean submitterEmailConflict) {
        this.submitterEmailConflict = submitterEmailConflict;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
