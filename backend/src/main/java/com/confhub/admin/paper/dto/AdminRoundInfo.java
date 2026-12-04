package com.confhub.admin.paper.dto;

import java.sql.Timestamp;

/**
 * 管理员详情展示的最新评审轮次摘要。
 */
public class AdminRoundInfo {

    private long roundId;
    private int roundNo;
    private String status;
    private int requiredReviewers;
    private Timestamp publishedAt;

    public long getRoundId() {
        return roundId;
    }

    public void setRoundId(long roundId) {
        this.roundId = roundId;
    }

    public int getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(int roundNo) {
        this.roundNo = roundNo;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getRequiredReviewers() {
        return requiredReviewers;
    }

    public void setRequiredReviewers(int requiredReviewers) {
        this.requiredReviewers = requiredReviewers;
    }

    public Timestamp getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(Timestamp publishedAt) {
        this.publishedAt = publishedAt;
    }
}
