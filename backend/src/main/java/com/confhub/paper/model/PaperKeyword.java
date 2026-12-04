package com.confhub.paper.model;

public class PaperKeyword {

    private long id;
    private long paperId;
    private int seqNo;
    private String keywordZh;
    private String keywordEn;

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

    public String getKeywordZh() {
        return keywordZh;
    }

    public void setKeywordZh(String keywordZh) {
        this.keywordZh = keywordZh;
    }

    public String getKeywordEn() {
        return keywordEn;
    }

    public void setKeywordEn(String keywordEn) {
        this.keywordEn = keywordEn;
    }
}
