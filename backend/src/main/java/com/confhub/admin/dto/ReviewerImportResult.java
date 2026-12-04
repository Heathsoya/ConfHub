package com.confhub.admin.dto;

public class ReviewerImportResult {

    private int row;
    private String email;
    private boolean success;
    private String message;

    public ReviewerImportResult() {
    }

    public ReviewerImportResult(int row, String email, boolean success, String message) {
        this.row = row;
        this.email = email;
        this.success = success;
        this.message = message;
    }

    public int getRow() {
        return row;
    }

    public void setRow(int row) {
        this.row = row;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
