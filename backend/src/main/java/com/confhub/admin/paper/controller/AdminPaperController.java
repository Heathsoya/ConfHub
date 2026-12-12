package com.confhub.admin.paper.controller;

import com.confhub.admin.paper.dto.AdminPaperDetailResponse;
import com.confhub.admin.paper.dto.AdminPaperListItem;
import com.confhub.admin.paper.dto.DecisionRequest;
import com.confhub.admin.paper.dto.RevisionRequest;
import com.confhub.admin.paper.service.AdminPaperService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.api.PageResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.common.security.RequireRole;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/papers")
@RequireRole("ADMIN")
public class AdminPaperController {

    private final AdminPaperService adminPaperService;

    public AdminPaperController(AdminPaperService adminPaperService) {
        this.adminPaperService = adminPaperService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AdminPaperListItem>> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String type,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(adminPaperService.list(q, status, type, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminPaperDetailResponse> detail(@PathVariable long id) {
        return ApiResponse.ok(adminPaperService.detail(id));
    }

    @PostMapping("/{id}/decision")
    public ApiResponse<AdminPaperDetailResponse> decide(
            HttpServletRequest request,
            @PathVariable long id,
            @RequestBody DecisionRequest body) {
        return ApiResponse.ok(adminPaperService.decide(
                AuthContext.requireUserId(request), id, body));
    }

    @PostMapping("/{id}/request-revision")
    public ApiResponse<AdminPaperDetailResponse> requestRevision(
            HttpServletRequest request,
            @PathVariable long id,
            @RequestBody(required = false) RevisionRequest body) {
        return ApiResponse.ok(adminPaperService.requestRevision(
                AuthContext.requireUserId(request), id, body));
    }
}
