package com.confhub.admin.alert.controller;

import com.confhub.admin.alert.dto.AdminAlertItem;
import com.confhub.admin.alert.service.AdminAlertService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.api.PageResponse;
import com.confhub.common.security.RequireRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/alerts")
@RequireRole("ADMIN")
public class AdminAlertController {

    private final AdminAlertService adminAlertService;

    public AdminAlertController(AdminAlertService adminAlertService) {
        this.adminAlertService = adminAlertService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AdminAlertItem>> list(
            @RequestParam(defaultValue = "false") boolean unread,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(adminAlertService.list(unread, page, size));
    }

    @PostMapping("/{id}/read")
    public ApiResponse<Void> markRead(@PathVariable long id) {
        adminAlertService.markRead(id);
        return ApiResponse.ok();
    }
}
