package com.confhub.user.dto;

import com.confhub.user.model.UserProfile;

public class ProfileResponse {

    private long userId;
    private String realName;
    private String namePinyin;
    private String gender;
    private String education;
    private String title;
    private String phone;
    private String workUnit;
    private String postalCode;
    private String address;
    private String personalWebsite;
    private String bio;
    private String photoPath;

    public static ProfileResponse from(UserProfile profile) {
        ProfileResponse response = new ProfileResponse();
        response.setUserId(profile.getUserId());
        response.setRealName(profile.getRealName());
        response.setNamePinyin(profile.getNamePinyin());
        response.setGender(profile.getGender());
        response.setEducation(profile.getEducation());
        response.setTitle(profile.getTitle());
        response.setPhone(profile.getPhone());
        response.setWorkUnit(profile.getWorkUnit());
        response.setPostalCode(profile.getPostalCode());
        response.setAddress(profile.getAddress());
        response.setPersonalWebsite(profile.getPersonalWebsite());
        response.setBio(profile.getBio());
        response.setPhotoPath(profile.getPhotoPath());
        return response;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getNamePinyin() {
        return namePinyin;
    }

    public void setNamePinyin(String namePinyin) {
        this.namePinyin = namePinyin;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getWorkUnit() {
        return workUnit;
    }

    public void setWorkUnit(String workUnit) {
        this.workUnit = workUnit;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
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
}
