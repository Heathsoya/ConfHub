package com.confhub.admin.paper.dto;

/**
 * 管理员要求修改论文时附带的说明，可为空。
 */
public class RevisionRequest {

    private String comment;

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }
}
