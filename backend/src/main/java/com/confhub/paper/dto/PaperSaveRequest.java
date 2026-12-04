package com.confhub.paper.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public class PaperSaveRequest {

    @NotBlank(message = "论文类型不能为空")
    @Size(max = 30, message = "论文类型过长")
    private String typeCode;

    // 草稿允许为空；提交送审时由 PaperService 预检 + 数据库触发器校验
    @Size(max = 500, message = "中文标题过长")
    private String titleZh;

    @Size(max = 500, message = "英文标题过长")
    private String titleEn;

    private String abstractZh;

    private String abstractEn;

    @Valid
    private List<Author> authors;

    @Valid
    private List<Keyword> keywords;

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

    public static class Author {

        @NotBlank(message = "作者姓名不能为空")
        @Size(max = 100, message = "作者姓名过长")
        private String name;

        @Size(max = 200, message = "作者拼音过长")
        private String namePinyin;

        @Size(max = 255, message = "作者邮箱过长")
        private String email;

        private Boolean coFirst;
        private Boolean corresponding;
        private Integer correspondingOrder;

        @Valid
        private List<Affiliation> affiliations;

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

        public Boolean getCoFirst() {
            return coFirst;
        }

        public void setCoFirst(Boolean coFirst) {
            this.coFirst = coFirst;
        }

        public Boolean getCorresponding() {
            return corresponding;
        }

        public void setCorresponding(Boolean corresponding) {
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

        @NotBlank(message = "署名单位不能为空")
        @Size(max = 300, message = "署名单位过长")
        private String affiliationName;

        @Size(max = 20, message = "邮编过长")
        private String postalCode;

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

        @Size(max = 100, message = "中文关键词过长")
        private String keywordZh;

        @Size(max = 100, message = "英文关键词过长")
        private String keywordEn;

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
}
