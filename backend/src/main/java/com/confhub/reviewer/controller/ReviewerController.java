package com.confhub.reviewer.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.common.security.RequireRole;
import com.confhub.reviewer.dto.ReviewerProfileResponse;
import com.confhub.reviewer.dto.ReviewerProfileUpdateRequest;
import com.confhub.reviewer.service.ReviewerService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reviewer")
public class ReviewerController {

    private final ReviewerService reviewerService;

    public ReviewerController(ReviewerService reviewerService) {
        this.reviewerService = reviewerService;
    }

    @PostMapping("/apply")
    public ApiResponse<Void> apply(HttpServletRequest request) {
        reviewerService.apply(AuthContext.requireUserId(request));
        return ApiResponse.ok();
    }

    @GetMapping("/profile")
    @RequireRole("REVIEWER")
    public ApiResponse<ReviewerProfileResponse> getProfile(HttpServletRequest request) {
        return ApiResponse.ok(reviewerService.getProfile(AuthContext.requireUserId(request)));
    }

    @PutMapping("/profile")
    @RequireRole("REVIEWER")
    public ApiResponse<ReviewerProfileResponse> updateProfile(
            HttpServletRequest request,
            @RequestBody ReviewerProfileUpdateRequest body) {
        return ApiResponse.ok(reviewerService.updateProfile(AuthContext.requireUserId(request), body));
    }
}
