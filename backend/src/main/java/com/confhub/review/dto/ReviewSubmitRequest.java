package com.confhub.review.dto;

/**
 * 评审提交请求。字段与课程评审表、reviews 表列一一对应。
 * 布尔值用 Boolean 是为了区分“没传”（按 false 处理）和业务校验。
 */
public class ReviewSubmitRequest {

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
    private Boolean detailQuality;
    private Boolean detailMajorRewrite;
    private Boolean detailWrongTopic;
    private String detailedComments;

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

    public Boolean getDetailQuality() {
        return detailQuality;
    }

    public void setDetailQuality(Boolean detailQuality) {
        this.detailQuality = detailQuality;
    }

    public Boolean getDetailMajorRewrite() {
        return detailMajorRewrite;
    }

    public void setDetailMajorRewrite(Boolean detailMajorRewrite) {
        this.detailMajorRewrite = detailMajorRewrite;
    }

    public Boolean getDetailWrongTopic() {
        return detailWrongTopic;
    }

    public void setDetailWrongTopic(Boolean detailWrongTopic) {
        this.detailWrongTopic = detailWrongTopic;
    }

    public String getDetailedComments() {
        return detailedComments;
    }

    public void setDetailedComments(String detailedComments) {
        this.detailedComments = detailedComments;
    }
}
