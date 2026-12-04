package com.confhub.admin.alert.dto;

import java.sql.Timestamp;

/**
 * 管理员提醒列表项。
 */
public class AdminAlertItem {

    private long id;
    private String alertType;
    private String title;
    private String content;
    private Long relatedPaperId;
    private boolean read;
    private Timestamp createdAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getAlertType() {
        return alertType;
    }

    public void setAlertType(String alertType) {
        this.alertType = alertType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Long getRelatedPaperId() {
        return relatedPaperId;
    }

    public void setRelatedPaperId(Long relatedPaperId) {
        this.relatedPaperId = relatedPaperId;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }
}
