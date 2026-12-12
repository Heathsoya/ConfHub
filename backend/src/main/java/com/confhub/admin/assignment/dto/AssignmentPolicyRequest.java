package com.confhub.admin.assignment.dto;

public class AssignmentPolicyRequest {

    private Boolean enabled;
    private Integer intervalMinutes;
    private Integer requiredReviewers;
    private Boolean autoPublish;

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Integer getIntervalMinutes() {
        return intervalMinutes;
    }

    public void setIntervalMinutes(Integer intervalMinutes) {
        this.intervalMinutes = intervalMinutes;
    }

    public Integer getRequiredReviewers() {
        return requiredReviewers;
    }

    public void setRequiredReviewers(Integer requiredReviewers) {
        this.requiredReviewers = requiredReviewers;
    }

    public Boolean getAutoPublish() {
        return autoPublish;
    }

    public void setAutoPublish(Boolean autoPublish) {
        this.autoPublish = autoPublish;
    }
}
