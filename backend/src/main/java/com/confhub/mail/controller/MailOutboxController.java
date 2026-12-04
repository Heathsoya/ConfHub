package com.confhub.mail.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.api.PageResponse;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.security.RequireRole;
import com.confhub.mail.model.MailOutboxItem;
import com.confhub.mail.service.MailService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@RequireRole("ADMIN")
public class MailOutboxController {

    private final MailService mailService;

    public MailOutboxController(MailService mailService) {
        this.mailService = mailService;
    }

    @GetMapping("/mail-outbox")
    public ApiResponse<PageResponse<MailOutboxItem>> list(@RequestParam(defaultValue = "1") int page,
                                                          @RequestParam(defaultValue = "20") int size) {
        if (page < 1) {
            throw new BusinessException(400, "页码必须大于 0");
        }
        if (size < 1 || size > 100) {
            throw new BusinessException(400, "每页数量应为 1-100");
        }
        return ApiResponse.ok(mailService.list(page, size));
    }
}
