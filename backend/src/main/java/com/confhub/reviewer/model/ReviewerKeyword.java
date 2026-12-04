package com.confhub.reviewer.model;

public class ReviewerKeyword {

    private long reviewerId;
    private String keywordZh;
    private String keywordEn;

    public long getReviewerId() {
        return reviewerId;
    }

    public void setReviewerId(long reviewerId) {
        this.reviewerId = reviewerId;
    }

    public String getKeywordZh() {
        return keywordZh;
    }

    public void setKeywordZh(String keywordZh) {
        this.keywordZh = keywordZh;
    }

    public String getKeywordEn() {
        return keywordEn;
    }

    public void setKeywordEn(String keywordEn) {
        this.keywordEn = keywordEn;
    }
}
