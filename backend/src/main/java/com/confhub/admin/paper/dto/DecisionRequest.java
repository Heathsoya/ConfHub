package com.confhub.admin.paper.dto;

/**
 * 管理员录用决定请求。
 */
public class DecisionRequest {

    private String decision;
    private String comment;

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
