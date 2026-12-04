package com.confhub.review.dto;

import com.confhub.review.model.Review;

import java.sql.Timestamp;

/**
 * 评审只读响应；提交成功和任务详情复用。
 */
public class ReviewResponse {

    private long id;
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

    public static ReviewResponse from(Review review) {
        ReviewResponse response = new ReviewResponse();
        response.setId(review.getId());
        response.setTopicConformity(review.getTopicConformity());
        response.setTopicCoverage(review.getTopicCoverage());
        response.setInnovation(review.getInnovation());
        response.setIntegrality(review.getIntegrality());
        response.setLiteraryPresentation(review.getLiteraryPresentation());
        response.setTechnicalDepth(review.getTechnicalDepth());
        response.setPresentationEnglish(review.getPresentationEnglish());
        response.setOverallOrganization(review.getOverallOrganization());
        response.setRecommendation(review.getRecommendation());
        response.setComments(review.getComments());
        response.setDetailQuality(review.isDetailQuality());
        response.setDetailMajorRewrite(review.isDetailMajorRewrite());
        response.setDetailWrongTopic(review.isDetailWrongTopic());
        response.setDetailedComments(review.getDetailedComments());
        response.setSubmittedAt(review.getSubmittedAt());
        return response;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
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
}
