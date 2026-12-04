package com.confhub.admin.paper.dto;

/**
 * 手动添加评审专家请求。
 */
public class AssignReviewerRequest {

    private Long reviewerId;

    public Long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(Long reviewerId) {
        this.reviewerId = reviewerId;
    }
}
