package com.confhub.reviewer.dto;

import com.confhub.admin.dto.ReviewerKeywordItem;

import java.util.List;

public class ReviewerProfileUpdateRequest {

    private Boolean available;
    private List<ReviewerKeywordItem> keywords;

    public Boolean getAvailable() {
        return available;
    }

    public void setAvailable(Boolean available) {
        this.available = available;
    }

    public List<ReviewerKeywordItem> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<ReviewerKeywordItem> keywords) {
        this.keywords = keywords;
    }
}
