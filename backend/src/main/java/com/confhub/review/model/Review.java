package com.confhub.review.model;

import java.sql.Timestamp;

/**
 * reviews 表一行。
 * 所有评分/建议字段都是数据库 CHECK 枚举，Service 提交前会先校验。
 */
public class Review {

    private long id;
    private long assignmentId;
    private String topicConformity;
    private String topicCoverage;
    private String innovation;
    private String integrality;
    private String literaryPresentation;
    private String technicalDepth;
    private String presentationEnglish;
    private String overallOrganization;
    private String recommendation;
    private String comments;
    private boolean detailQuality;
    private boolean detailMajorRewrite;
    private boolean detailWrongTopic;
    private String detailedComments;
    private Timestamp submittedAt;
    private Timestamp updatedAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getAssignmentId() {
        return assignmentId;
    }

    public void setAssignmentId(long assignmentId) {
        this.assignmentId = assignmentId;
    }

    public String getTopicConformity() {
        return topicConformity;
    }

    public void setTopicConformity(String topicConformity) {
        this.topicConformity = topicConformity;
    }

    public String getTopicCoverage() {
        return topicCoverage;
    }

    public void setTopicCoverage(String topicCoverage) {
        this.topicCoverage = topicCoverage;
    }

    public String getInnovation() {
        return innovation;
    }

    public void setInnovation(String innovation) {
        this.innovation = innovation;
    }

    public String getIntegrality() {
        return integrality;
    }

    public void setIntegrality(String integrality) {
        this.integrality = integrality;
    }

    public String getLiteraryPresentation() {
        return literaryPresentation;
    }

    public void setLiteraryPresentation(String literaryPresentation) {
        this.literaryPresentation = literaryPresentation;
    }

    public String getTechnicalDepth() {
        return technicalDepth;
    }

    public void setTechnicalDepth(String technicalDepth) {
        this.technicalDepth = technicalDepth;
    }

    public String getPresentationEnglish() {
        return presentationEnglish;
    }

    public void setPresentationEnglish(String presentationEnglish) {
        this.presentationEnglish = presentationEnglish;
    }

    public String getOverallOrganization() {
        return overallOrganization;
    }

    public void setOverallOrganization(String overallOrganization) {
        this.overallOrganization = overallOrganization;
    }

    public String getRecommendation() {
        return recommendation;
    }

    public void setRecommendation(String recommendation) {
        this.recommendation = recommendation;
    }

    public String getComments() {
        return comments;
    }

    public void setComments(String comments) {
        this.comments = comments;
    }

    public boolean isDetailQuality() {
        return detailQuality;
    }

    public void setDetailQuality(boolean detailQuality) {
        this.detailQuality = detailQuality;
    }

    public boolean isDetailMajorRewrite() {
        return detailMajorRewrite;
    }

    public void setDetailMajorRewrite(boolean detailMajorRewrite) {
        this.detailMajorRewrite = detailMajorRewrite;
    }

    public boolean isDetailWrongTopic() {
        return detailWrongTopic;
    }

    public void setDetailWrongTopic(boolean detailWrongTopic) {
        this.detailWrongTopic = detailWrongTopic;
    }

    public String getDetailedComments() {
        return detailedComments;
    }

    public void setDetailedComments(String detailedComments) {
        this.detailedComments = detailedComments;
    }

    public Timestamp getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Timestamp submittedAt) {
        this.submittedAt = submittedAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
