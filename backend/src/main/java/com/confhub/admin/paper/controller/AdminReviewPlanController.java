package com.confhub.admin.paper.controller;

import com.confhub.admin.paper.dto.AdminReviewRoundResponse;
import com.confhub.admin.paper.dto.AssignReviewerRequest;
import com.confhub.admin.paper.dto.CreateRoundRequest;
import com.confhub.admin.paper.service.AdminReviewPlanService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.common.security.RequireRole;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/papers")
@RequireRole("ADMIN")
public class AdminReviewPlanController {

    private final AdminReviewPlanService adminReviewPlanService;

    public AdminReviewPlanController(AdminReviewPlanService adminReviewPlanService) {
        this.adminReviewPlanService = adminReviewPlanService;
    }

    @PostMapping("/{paperId}/review-rounds")
    public ApiResponse<AdminReviewRoundResponse> createRound(
            @PathVariable long paperId,
            @RequestBody(required = false) CreateRoundRequest body) {
        return ApiResponse.ok(adminReviewPlanService.createRound(paperId, body));
    }

    @GetMapping("/{paperId}/review-rounds/{roundId}")
    public ApiResponse<AdminReviewRoundResponse> getRound(
            @PathVariable long paperId,
            @PathVariable long roundId) {
        return ApiResponse.ok(adminReviewPlanService.getRound(paperId, roundId));
    }

    @PostMapping("/{paperId}/review-rounds/{roundId}/auto-assign")
    public ApiResponse<AdminReviewRoundResponse> autoAssign(
            HttpServletRequest request,
            @PathVariable long paperId,
            @PathVariable long roundId) {
        return ApiResponse.ok(adminReviewPlanService.autoAssign(
                AuthContext.requireUserId(request), paperId, roundId));
    }

    @PostMapping("/{paperId}/review-rounds/{roundId}/assignments")
    public ApiResponse<AdminReviewRoundResponse> addAssignment(
            HttpServletRequest request,
            @PathVariable long paperId,
            @PathVariable long roundId,
            @RequestBody AssignReviewerRequest body) {
        return ApiResponse.ok(adminReviewPlanService.addAssignment(
                AuthContext.requireUserId(request), paperId, roundId, body));
    }

    @DeleteMapping("/{paperId}/review-rounds/{roundId}/assignments/{assignmentId}")
    public ApiResponse<AdminReviewRoundResponse> removeAssignment(
            @PathVariable long paperId,
            @PathVariable long roundId,
            @PathVariable long assignmentId) {
        return ApiResponse.ok(adminReviewPlanService.removeAssignment(
                paperId, roundId, assignmentId));
    }

    @PostMapping("/{paperId}/review-rounds/{roundId}/publish")
    public ApiResponse<AdminReviewRoundResponse> publish(
            HttpServletRequest request,
            @PathVariable long paperId,
            @PathVariable long roundId) {
        return ApiResponse.ok(adminReviewPlanService.publish(
                AuthContext.requireUserId(request), paperId, roundId));
    }
}
