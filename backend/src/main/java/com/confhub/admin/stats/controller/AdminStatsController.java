package com.confhub.admin.stats.controller;

import com.confhub.admin.stats.dto.AdminStatsResponse;
import com.confhub.admin.stats.service.AdminStatsService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.RequireRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/stats")
@RequireRole("ADMIN")
public class AdminStatsController {

    private final AdminStatsService adminStatsService;

    public AdminStatsController(AdminStatsService adminStatsService) {
        this.adminStatsService = adminStatsService;
    }

    @GetMapping
    public ApiResponse<AdminStatsResponse> stats() {
        return ApiResponse.ok(adminStatsService.stats());
    }
}
