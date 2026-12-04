package com.confhub.admin.paper.dto;

import com.confhub.review.dto.ReviewResponse;

/**
 * 管理员查看的评审意见：评审人 + 结构化评审内容。
 */
public class AdminReviewItem {

    private long assignmentId;
    private String reviewerName;
    private String reviewerEmail;
    private ReviewResponse review;

    public long getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(long assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getReviewerName() {
        return reviewerName;
    }

    public void setReviewerName(String reviewerName) {
        this.reviewerName = reviewerName;
    }

    public String getReviewerEmail() {
        return reviewerEmail;
    }

    public void setReviewerEmail(String reviewerEmail) {
        this.reviewerEmail = reviewerEmail;
    }

    public ReviewResponse getReview() {
        return review;
    }

    public void setReview(ReviewResponse review) {
        this.review = review;
    }
}
