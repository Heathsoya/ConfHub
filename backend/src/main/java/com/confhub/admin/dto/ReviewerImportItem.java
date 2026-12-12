package com.confhub.admin.dto;

import java.util.List;

public class ReviewerImportItem {

    private String name;
    private String email;
    private String gender;
    private String workUnit;
    private String address;
    private String postalCode;
    private String personalWebsite;
    private String bio;
    private String photoPath;
    private Integer maxPapers;
    private List<ReviewerKeywordItem> keywords;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getWorkUnit() {
        return workUnit;
    }

    public void setWorkUnit(String workUnit) {
        this.workUnit = workUnit;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getPersonalWebsite() {
        return personalWebsite;
    }

    public void setPersonalWebsite(String personalWebsite) {
        this.personalWebsite = personalWebsite;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public void setPhotoPath(String photoPath) {
        this.photoPath = photoPath;
    }

    public Integer getMaxPapers() {
        return maxPapers;
    }

    public void setMaxPapers(Integer maxPapers) {
        this.maxPapers = maxPapers;
    }

    public List<ReviewerKeywordItem> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<ReviewerKeywordItem> keywords) {
        this.keywords = keywords;
    }
}
