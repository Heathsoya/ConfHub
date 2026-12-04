package com.confhub.review.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.common.security.RequireRole;
import com.confhub.review.dto.ReviewAssignmentDetailResponse;
import com.confhub.review.dto.ReviewResponse;
import com.confhub.review.dto.ReviewSubmitRequest;
import com.confhub.review.dto.ReviewWorkbenchItem;
import com.confhub.review.service.ReviewService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reviewer")
@RequireRole("REVIEWER")
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/workbench")
    public ApiResponse<List<ReviewWorkbenchItem>> workbench(HttpServletRequest request) {
        return ApiResponse.ok(reviewService.workbench(AuthContext.requireUserId(request)));
    }

    @GetMapping("/assignments/{assignmentId}")
    public ApiResponse<ReviewAssignmentDetailResponse> detail(
            HttpServletRequest request,
            @PathVariable long assignmentId) {
        return ApiResponse.ok(reviewService.getAssignment(
                AuthContext.requireUserId(request), assignmentId));
    }

    @PostMapping("/assignments/{assignmentId}/review")
    public ApiResponse<ReviewResponse> submit(
            HttpServletRequest request,
            @PathVariable long assignmentId,
            @RequestBody ReviewSubmitRequest body) {
        return ApiResponse.ok(reviewService.submitReview(
                AuthContext.requireUserId(request), assignmentId, body));
    }
}
