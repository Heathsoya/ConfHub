package com.confhub.admin.controller;

import com.confhub.admin.dto.ReviewerImportItem;
import com.confhub.admin.dto.ReviewerImportResult;
import com.confhub.admin.service.AdminAccountService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.RequireRole;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequireRole("ADMIN")
public class AdminReviewerController {

    private final AdminAccountService adminAccountService;

    public AdminReviewerController(AdminAccountService adminAccountService) {
        this.adminAccountService = adminAccountService;
    }

    @PostMapping("/reviewers/import")
    public ApiResponse<List<ReviewerImportResult>> importReviewers(
            @RequestBody List<ReviewerImportItem> items) {
        return ApiResponse.ok(adminAccountService.importReviewers(items));
    }
}
