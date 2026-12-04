package com.confhub.review.dto;

import java.sql.Timestamp;

/**
 * 评审工作台列表项：分配信息 + 论文摘要信息。
 * keywords 用字符串拼接，工作台只展示，不参与编辑。
 */
public class ReviewWorkbenchItem {

    private long assignmentId;
    private String assignmentStatus;
    private Timestamp assignedAt;
    private long paperId;
    private String paperNo;
    private String titleZh;
    private String titleEn;
    private String typeName;
    private String paperStatus;
    private String paperStatusName;
    private String keywords;
    private Timestamp reviewSubmittedAt;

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

    public String getTypeName() {
        return typeName;
    }

    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    public String getPaperStatus() {
        return paperStatus;
    }

    public void setPaperStatus(String paperStatus) {
        this.paperStatus = paperStatus;
    }

    public String getPaperStatusName() {
        return paperStatusName;
    }

    public void setPaperStatusName(String paperStatusName) {
        this.paperStatusName = paperStatusName;
    }

    public String getKeywords() {
        return keywords;
    }

    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }

    public Timestamp getReviewSubmittedAt() {
        return reviewSubmittedAt;
    }

    public void setReviewSubmittedAt(Timestamp reviewSubmittedAt) {
        this.reviewSubmittedAt = reviewSubmittedAt;
    }
}
