package com.confhub.paper.model;

public class PaperAuthor {

    private long id;
    private long paperId;
    private int seqNo;
    private String name;
    private String namePinyin;
    private String email;
    private boolean coFirst;
    private boolean corresponding;
    private Integer correspondingOrder;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getPaperId() {
        return paperId;
    }

    public void setPaperId(long paperId) {
        this.paperId = paperId;
    }

    public int getSeqNo() {
        return seqNo;
    }

    public void setSeqNo(int seqNo) {
        this.seqNo = seqNo;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getNamePinyin() {
        return namePinyin;
    }

    public void setNamePinyin(String namePinyin) {
        this.namePinyin = namePinyin;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public boolean isCoFirst() {
        return coFirst;
    }

    public void setCoFirst(boolean coFirst) {
        this.coFirst = coFirst;
    }

    public boolean isCorresponding() {
        return corresponding;
    }

    public void setCorresponding(boolean corresponding) {
        this.corresponding = corresponding;
    }

    public Integer getCorrespondingOrder() {
        return correspondingOrder;
    }

    public void setCorrespondingOrder(Integer correspondingOrder) {
        this.correspondingOrder = correspondingOrder;
    }
}
