package com.confhub.admin.assignment.controller;

import com.confhub.admin.assignment.dto.AssignmentPolicyRequest;
import com.confhub.admin.assignment.dto.AutoAssignmentRunResult;
import com.confhub.admin.assignment.model.AutoAssignmentPolicy;
import com.confhub.admin.assignment.service.AutoAssignmentService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.common.security.RequireRole;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/assignment-policy")
@RequireRole("ADMIN")
public class AdminAssignmentPolicyController {

    private final AutoAssignmentService autoAssignmentService;

    public AdminAssignmentPolicyController(AutoAssignmentService autoAssignmentService) {
        this.autoAssignmentService = autoAssignmentService;
    }

    @GetMapping
    public ApiResponse<AutoAssignmentPolicy> get() {
        return ApiResponse.ok(autoAssignmentService.getPolicy());
    }

    @PutMapping
    public ApiResponse<AutoAssignmentPolicy> update(
            HttpServletRequest request,
            @RequestBody AssignmentPolicyRequest body) {
        return ApiResponse.ok(autoAssignmentService.updatePolicy(
                AuthContext.requireUserId(request), body));
    }

    @PostMapping("/run")
    public ApiResponse<AutoAssignmentRunResult> runNow(HttpServletRequest request) {
        return ApiResponse.ok(autoAssignmentService.runNow(
                AuthContext.requireUserId(request)));
    }
}
