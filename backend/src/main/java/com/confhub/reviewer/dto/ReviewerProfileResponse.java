package com.confhub.reviewer.dto;

import com.confhub.admin.dto.ReviewerKeywordItem;

import java.util.List;

public class ReviewerProfileResponse {

    private long userId;
    private String email;
    private String realName;
    private String workUnit;
    private int maxPapers;
    private boolean available;
    private List<ReviewerKeywordItem> keywords;

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getWorkUnit() {
        return workUnit;
    }

    public void setWorkUnit(String workUnit) {
        this.workUnit = workUnit;
    }

    public int getMaxPapers() {
        return maxPapers;
    }

    public void setMaxPapers(int maxPapers) {
        this.maxPapers = maxPapers;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public List<ReviewerKeywordItem> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<ReviewerKeywordItem> keywords) {
        this.keywords = keywords;
    }
}
