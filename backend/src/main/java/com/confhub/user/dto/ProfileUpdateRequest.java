package com.confhub.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class ProfileUpdateRequest {

    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 100, message = "真实姓名长度不能超过 100")
    private String realName;

    @Size(max = 200, message = "拼音长度不能超过 200")
    private String namePinyin;

    @NotBlank(message = "性别不能为空")
    @Pattern(regexp = "MALE|FEMALE|OTHER", message = "性别取值不合法")
    private String gender;

    @NotBlank(message = "学历不能为空")
    @Size(max = 50, message = "学历长度不能超过 50")
    private String education;

    @NotBlank(message = "职称不能为空")
    @Size(max = 100, message = "职称长度不能超过 100")
    private String title;

    @NotBlank(message = "联系电话不能为空")
    @Size(max = 30, message = "联系电话长度不能超过 30")
    private String phone;

    @NotBlank(message = "工作单位不能为空")
    @Size(max = 200, message = "工作单位长度不能超过 200")
    private String workUnit;

    @NotBlank(message = "邮编不能为空")
    @Size(max = 20, message = "邮编长度不能超过 20")
    private String postalCode;

    @Size(max = 300, message = "通讯地址长度不能超过 300")
    private String address;

    @Size(max = 300, message = "个人主页长度不能超过 300")
    private String personalWebsite;

    @Size(max = 2000, message = "个人简介长度不能超过 2000")
    private String bio;

    @Size(max = 500, message = "照片地址长度不能超过 500")
    private String photoPath;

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
