package com.confhub.paper.model;

public class Paper {

    private long id;
    private String paperNo;
    private long submitterId;
    private String typeCode;
    private String titleZh;
    private String titleEn;
    private String abstractZh;
    private String abstractEn;
    private String status;
    private String finalFileName;
    private String finalFilePath;
    private java.sql.Timestamp finalSubmittedAt;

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

    public long getSubmitterId() {
        return submitterId;
    }

    public void setSubmitterId(long submitterId) {
        this.submitterId = submitterId;
    }

    public String getTypeCode() {
        return typeCode;
    }

    public void setTypeCode(String typeCode) {
        this.typeCode = typeCode;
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

    public String getFinalFileName() {
        return finalFileName;
    }

    public void setFinalFileName(String finalFileName) {
        this.finalFileName = finalFileName;
    }

    public String getFinalFilePath() {
        return finalFilePath;
    }

    public void setFinalFilePath(String finalFilePath) {
        this.finalFilePath = finalFilePath;
    }

    public java.sql.Timestamp getFinalSubmittedAt() {
        return finalSubmittedAt;
    }

    public void setFinalSubmittedAt(java.sql.Timestamp finalSubmittedAt) {
        this.finalSubmittedAt = finalSubmittedAt;
    }
}
