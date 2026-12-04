package com.confhub.paper.model;

public class AuthorAffiliation {

    private long id;
    private long paperAuthorId;
    private int seqNo;
    private String affiliationName;
    private String postalCode;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getPaperAuthorId() {
        return paperAuthorId;
    }

    public void setPaperAuthorId(long paperAuthorId) {
        this.paperAuthorId = paperAuthorId;
    }

    public int getSeqNo() {
        return seqNo;
    }

    public void setSeqNo(int seqNo) {
        this.seqNo = seqNo;
    }

    public String getAffiliationName() {
        return affiliationName;
    }

    public void setAffiliationName(String affiliationName) {
        this.affiliationName = affiliationName;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }
}
