package com.confhub.admin.paper.dto;

import java.sql.Timestamp;

/**
 * 管理员详情用的投稿人/决定信息，与论文主体分表查询。
 */
public class AdminPaperMeta {

    private String submitterEmail;
    private String submitterName;
    private String decision;
    private String decisionComment;
    private Timestamp decidedAt;
    private String finalFileName;
    private Timestamp finalSubmittedAt;

    public String getSubmitterEmail() {
        return submitterEmail;
    }

    public void setSubmitterEmail(String submitterEmail) {
        this.submitterEmail = submitterEmail;
    }

    public String getSubmitterName() {
        return submitterName;
    }

    public void setSubmitterName(String submitterName) {
        this.submitterName = submitterName;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public String getDecisionComment() {
        return decisionComment;
    }

    public void setDecisionComment(String decisionComment) {
        this.decisionComment = decisionComment;
    }

    public Timestamp getDecidedAt() {
        return decidedAt;
    }

    public void setDecidedAt(Timestamp decidedAt) {
        this.decidedAt = decidedAt;
    }

    public String getFinalFileName() {
        return finalFileName;
    }

    public void setFinalFileName(String finalFileName) {
        this.finalFileName = finalFileName;
    }

    public Timestamp getFinalSubmittedAt() {
        return finalSubmittedAt;
    }

    public void setFinalSubmittedAt(Timestamp finalSubmittedAt) {
        this.finalSubmittedAt = finalSubmittedAt;
    }
}
