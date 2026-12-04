package com.confhub.admin.stats.dto;

/**
 * 投稿趋势按月统计。
 */
public class AdminTrendItem {

    private String month;
    private long paperCount;

    public AdminTrendItem() {
    }

    public AdminTrendItem(String month, long paperCount) {
        this.month = month;
        this.paperCount = paperCount;
    }

    public String getMonth() {
        return month;
    }

    public void setMonth(String month) {
        this.month = month;
    }

    public long getPaperCount() {
        return paperCount;
    }

    public void setPaperCount(long paperCount) {
        this.paperCount = paperCount;
    }
}
