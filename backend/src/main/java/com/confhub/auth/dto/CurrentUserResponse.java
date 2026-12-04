package com.confhub.auth.dto;

import com.confhub.user.dto.ProfileResponse;

import java.util.List;

public class CurrentUserResponse {

    private long id;
    private String email;
    private List<String> roles;
    private ProfileResponse profile;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public ProfileResponse getProfile() {
        return profile;
    }

    public void setProfile(ProfileResponse profile) {
        this.profile = profile;
    }
}
