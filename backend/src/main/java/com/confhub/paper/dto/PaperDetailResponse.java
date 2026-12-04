package com.confhub.paper.dto;

import java.sql.Timestamp;
import java.util.List;

public class PaperDetailResponse {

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
    private String finalFileName;
    private Timestamp finalSubmittedAt;
    private List<Author> authors;
    private List<Keyword> keywords;
    private List<File> files;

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

    public String getFinalFileName() {
        return finalFileName;
    }

    public void setFinalFileName(String finalFileName) {
        this.finalFileName = finalFileName;
    }

    public Timestamp getFinalSubmittedAt() {
        return finalSubmittedAt;
    }

    public void setFinalSubmittedAt(Timestamp finalSubmittedAt) {
        this.finalSubmittedAt = finalSubmittedAt;
    }

    public List<Author> getAuthors() {
        return authors;
    }

    public void setAuthors(List<Author> authors) {
        this.authors = authors;
    }

    public List<Keyword> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<Keyword> keywords) {
        this.keywords = keywords;
    }

    public List<File> getFiles() {
        return files;
    }

    public void setFiles(List<File> files) {
        this.files = files;
    }

    public static class Author {

        private long id;
        private int seqNo;
        private String name;
        private String namePinyin;
        private String email;
        private boolean coFirst;
        private boolean corresponding;
        private Integer correspondingOrder;
        private List<Affiliation> affiliations;

        public long getId() {
            return id;
        }

        public void setId(long id) {
            this.id = id;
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

        public List<Affiliation> getAffiliations() {
            return affiliations;
        }

        public void setAffiliations(List<Affiliation> affiliations) {
            this.affiliations = affiliations;
        }
    }

    public static class Affiliation {

        private int seqNo;
        private String affiliationName;
        private String postalCode;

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

    public static class Keyword {

        private int seqNo;
        private String keywordZh;
        private String keywordEn;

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

    public static class File {

        private long id;
        private String fileType;
        private String originalName;
        private String mimeType;
        private long sizeBytes;
        private Timestamp uploadedAt;

        public long getId() {
            return id;
        }

        public void setId(long id) {
            this.id = id;
        }

        public String getFileType() {
            return fileType;
        }

        public void setFileType(String fileType) {
            this.fileType = fileType;
        }

        public String getOriginalName() {
            return originalName;
        }

        public void setOriginalName(String originalName) {
            this.originalName = originalName;
        }

        public String getMimeType() {
            return mimeType;
        }

        public void setMimeType(String mimeType) {
            this.mimeType = mimeType;
        }

        public long getSizeBytes() {
            return sizeBytes;
        }

        public void setSizeBytes(long sizeBytes) {
            this.sizeBytes = sizeBytes;
        }

        public Timestamp getUploadedAt() {
            return uploadedAt;
        }

        public void setUploadedAt(Timestamp uploadedAt) {
            this.uploadedAt = uploadedAt;
        }
    }
}
