package com.confhub.user.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.user.dto.ProfileResponse;
import com.confhub.user.dto.ProfileUpdateRequest;
import com.confhub.user.service.ProfileService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ApiResponse<ProfileResponse> get(HttpServletRequest request) {
        long userId = AuthContext.requireUserId(request);
        return ApiResponse.ok(profileService.get(userId));
    }

    @PutMapping
    public ApiResponse<ProfileResponse> update(HttpServletRequest request,
                                               @Valid @RequestBody ProfileUpdateRequest body) {
        long userId = AuthContext.requireUserId(request);
        return ApiResponse.ok(profileService.update(userId, body));
    }
}
