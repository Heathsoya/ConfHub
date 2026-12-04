package com.confhub.paper.dto;

import java.sql.Timestamp;

public class PaperListItemResponse {

    private long id;
    private String paperNo;
    private String typeCode;
    private String typeName;
    private String titleZh;
    private String titleEn;
    private String abstractZh;
    private String abstractEn;
    private String status;
    private String statusName;
    private Timestamp submittedAt;
    private String authorNames;
    private long keywordCount;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getPaperNo() {
        return paperNo;
    }

    public void setPaperNo(String paperNo) {
        this.paperNo = paperNo;
    }

    public String getTypeCode() {
        return typeCode;
    }

    public void setTypeCode(String typeCode) {
        this.typeCode = typeCode;
    }

    public String getTypeName() {
        return typeName;
    }

    public void setTypeName(String typeName) {
        this.typeName = typeName;
    }

    public String getTitleZh() {
        return titleZh;
    }

    public void setTitleZh(String titleZh) {
        this.titleZh = titleZh;
    }

    public String getTitleEn() {
        return titleEn;
    }

    public void setTitleEn(String titleEn) {
        this.titleEn = titleEn;
    }

    public String getAbstractZh() {
        return abstractZh;
    }

    public void setAbstractZh(String abstractZh) {
        this.abstractZh = abstractZh;
    }

    public String getAbstractEn() {
        return abstractEn;
    }

    public void setAbstractEn(String abstractEn) {
        this.abstractEn = abstractEn;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStatusName() {
        return statusName;
    }

    public void setStatusName(String statusName) {
        this.statusName = statusName;
    }

    public Timestamp getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Timestamp submittedAt) {
        this.submittedAt = submittedAt;
    }

    public String getAuthorNames() {
        return authorNames;
    }

    public void setAuthorNames(String authorNames) {
        this.authorNames = authorNames;
    }

    public long getKeywordCount() {
        return keywordCount;
    }

    public void setKeywordCount(long keywordCount) {
        this.keywordCount = keywordCount;
    }
}
