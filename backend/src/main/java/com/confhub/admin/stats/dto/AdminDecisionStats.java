package com.confhub.admin.stats.dto;

/**
 * 录用统计。
 */
public class AdminDecisionStats {

    private long decidedCount;
    private long acceptedCount;
    private long rejectedCount;
    private double acceptanceRate;

    public long getDecidedCount() {
        return decidedCount;
    }

    public void setDecidedCount(long decidedCount) {
        this.decidedCount = decidedCount;
    }

    public long getAcceptedCount() {
        return acceptedCount;
    }

    public void setAcceptedCount(long acceptedCount) {
        this.acceptedCount = acceptedCount;
    }

    public long getRejectedCount() {
        return rejectedCount;
    }

    public void setRejectedCount(long rejectedCount) {
        this.rejectedCount = rejectedCount;
    }

    public double getAcceptanceRate() {
        return acceptanceRate;
    }

    public void setAcceptanceRate(double acceptanceRate) {
        this.acceptanceRate = acceptanceRate;
    }
}
