package com.confhub.admin.controller;

import com.confhub.admin.service.AdminAccountService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.RequireRole;
import com.confhub.expert.dto.ExpertListItem;
import com.confhub.expert.dto.SpeakerCreateRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequireRole("ADMIN")
public class AdminExpertController {

    private final AdminAccountService adminAccountService;

    public AdminExpertController(AdminAccountService adminAccountService) {
        this.adminAccountService = adminAccountService;
    }

    @PostMapping("/experts")
    public ApiResponse<ExpertListItem> create(@Valid @RequestBody SpeakerCreateRequest request) {
        return ApiResponse.ok(adminAccountService.createSpeaker(request));
    }

    @GetMapping("/experts")
    public ApiResponse<List<ExpertListItem>> list() {
        return ApiResponse.ok(adminAccountService.listSpeakers());
    }
}
