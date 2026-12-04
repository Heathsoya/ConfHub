package com.confhub.paper.dto;

import java.sql.Timestamp;

/**
 * 作者定稿上传后的响应。
 */
public class PaperFinalFileResponse {

    private String fileName;
    private Timestamp submittedAt;

    public PaperFinalFileResponse() {
    }

    public PaperFinalFileResponse(String fileName, Timestamp submittedAt) {
        this.fileName = fileName;
        this.submittedAt = submittedAt;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public Timestamp getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(Timestamp submittedAt) {
        this.submittedAt = submittedAt;
    }
}
