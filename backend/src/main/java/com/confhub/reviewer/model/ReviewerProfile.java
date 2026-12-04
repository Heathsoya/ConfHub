package com.confhub.reviewer.model;

public class ReviewerProfile {

    private long userId;
    private int maxPapers;
    private boolean available;

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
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
}
