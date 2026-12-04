package com.confhub.review.dto;

import com.confhub.paper.dto.PaperDetailResponse;

import java.sql.Timestamp;

/**
 * 评审任务详情：分配/轮次信息 + 论文完整详情 + 已提交的评审（可能为 null）。
 */
public class ReviewAssignmentDetailResponse {

    private long assignmentId;
    private String assignmentStatus;
    private Timestamp assignedAt;
    private long roundId;
    private int roundNo;
    private PaperDetailResponse paper;
    private ReviewResponse review;

    public long getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(long assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getAssignmentStatus() {
        return assignmentStatus;
    }

    public void setAssignmentStatus(String assignmentStatus) {
        this.assignmentStatus = assignmentStatus;
    }

    public Timestamp getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(Timestamp assignedAt) {
        this.assignedAt = assignedAt;
    }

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

    public PaperDetailResponse getPaper() {
        return paper;
    }

    public void setPaper(PaperDetailResponse paper) {
        this.paper = paper;
    }

    public ReviewResponse getReview() {
        return review;
    }

    public void setReview(ReviewResponse review) {
        this.review = review;
    }
}
