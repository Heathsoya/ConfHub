package com.confhub.admin.paper.dto;

import java.sql.Timestamp;
import java.util.List;

/**
 * 管理员评审方案详情：轮次 + 已分配 + 候选评分 + 提醒。
 */
public class AdminReviewRoundResponse {

    private long paperId;
    private String paperNo;
    private String paperTitle;
    private long roundId;
    private int roundNo;
    private String status;
    private int requiredReviewers;
    private Timestamp publishedAt;
    private List<AdminAssignmentItem> assignments;
    private List<AdminCandidateItem> candidates;
    private List<String> warnings;

    public long getPaperId() {
        return paperId;
    }

    public void setPaperId(long paperId) {
        this.paperId = paperId;
    }

    public String getPaperNo() {
        return paperNo;
    }

    public void setPaperNo(String paperNo) {
        this.paperNo = paperNo;
    }

    public String getPaperTitle() {
        return paperTitle;
    }

    public void setPaperTitle(String paperTitle) {
        this.paperTitle = paperTitle;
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

    public List<AdminAssignmentItem> getAssignments() {
        return assignments;
    }

    public void setAssignments(List<AdminAssignmentItem> assignments) {
        this.assignments = assignments;
    }

    public List<AdminCandidateItem> getCandidates() {
        return candidates;
    }

    public void setCandidates(List<AdminCandidateItem> candidates) {
        this.candidates = candidates;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }
}
