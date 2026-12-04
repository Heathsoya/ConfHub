package com.confhub.admin.paper.dto;

import java.sql.Timestamp;

/**
 * 管理员论文列表项：论文 + 投稿人 + 评审票数汇总。
 */
public class AdminPaperListItem {

    private long id;
    private String paperNo;
    private String typeCode;
    private String typeName;
    private String titleZh;
    private String titleEn;
    private String submitterEmail;
    private String submitterName;
    private String authorNames;
    private long keywordCount;
    private String status;
    private String statusName;
    private Timestamp submittedAt;
    private String decision;
    private long reviewCount;
    private long acceptVotes;
    private long rejectVotes;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getPaperNo() {
        return paperNo;
    }

    public void setPaperNo(String paperNo) {
        this.paperNo = paperNo;
    }

    public String getTypeCode() {
        return typeCode;
    }

    public void setTypeCode(String typeCode) {
        this.typeCode = typeCode;
    }

    public String getTypeName() {
        return typeName;
    }

    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    public String getTitleZh() {
        return titleZh;
    }

    public void setTitleZh(String titleZh) {
        this.titleZh = titleZh;
    }

    public String getTitleEn() {
        return titleEn;
    }

    public void setTitleEn(String titleEn) {
        this.titleEn = titleEn;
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

    public String getAuthorNames() {
        return authorNames;
    }

    public void setAuthorNames(String authorNames) {
        this.authorNames = authorNames;
    }

    public long getKeywordCount() {
        return keywordCount;
    }

    public void setKeywordCount(long keywordCount) {
        this.keywordCount = keywordCount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusName() {
        return statusName;
    }

    public void setStatusName(String statusName) {
        this.statusName = statusName;
    }

    public Timestamp getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Timestamp submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getDecision() {
        return decision;
    }

    public void setDecision(String decision) {
        this.decision = decision;
    }

    public long getReviewCount() {
        return reviewCount;
    }

    public void setReviewCount(long reviewCount) {
        this.reviewCount = reviewCount;
    }

    public long getAcceptVotes() {
        return acceptVotes;
    }

    public void setAcceptVotes(long acceptVotes) {
        this.acceptVotes = acceptVotes;
    }

    public long getRejectVotes() {
        return rejectVotes;
    }

    public void setRejectVotes(long rejectVotes) {
        this.rejectVotes = rejectVotes;
    }
}
