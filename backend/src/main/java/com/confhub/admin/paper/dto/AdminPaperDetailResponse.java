package com.confhub.admin.paper.dto;

import com.confhub.paper.dto.PaperDetailResponse;

import java.sql.Timestamp;
import java.util.List;

/**
 * 管理员论文详情：论文主体 + 投稿人/决定 + 最新轮次 + 分配 + 评审意见。
 */
public class AdminPaperDetailResponse {

    private PaperDetailResponse paper;
    private String submitterEmail;
    private String submitterName;
    private AdminRoundInfo round;
    private List<AdminAssignmentItem> assignments;
    private List<AdminReviewItem> reviews;
    private String decision;
    private String decisionComment;
    private Timestamp decidedAt;
    private String finalFileName;
    private Timestamp finalSubmittedAt;

    public PaperDetailResponse getPaper() {
        return paper;
    }

    public void setPaper(PaperDetailResponse paper) {
        this.paper = paper;
    }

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

    public AdminRoundInfo getRound() {
        return round;
    }

    public void setRound(AdminRoundInfo round) {
        this.round = round;
    }

    public List<AdminAssignmentItem> getAssignments() {
        return assignments;
    }

    public void setAssignments(List<AdminAssignmentItem> assignments) {
        this.assignments = assignments;
    }

    public List<AdminReviewItem> getReviews() {
        return reviews;
    }

    public void setReviews(List<AdminReviewItem> reviews) {
        this.reviews = reviews;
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
