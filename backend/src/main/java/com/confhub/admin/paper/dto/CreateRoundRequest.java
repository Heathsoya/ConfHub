package com.confhub.admin.paper.dto;

/**
 * 创建评审方案请求；requiredReviewers 不传默认 2。
 */
public class CreateRoundRequest {

    private Integer requiredReviewers;

    public Integer getRequiredReviewers() {
        return requiredReviewers;
    }

    public void setRequiredReviewers(Integer requiredReviewers) {
        this.requiredReviewers = requiredReviewers;
    }
}
