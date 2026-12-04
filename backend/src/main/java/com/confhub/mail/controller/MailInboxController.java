package com.confhub.mail.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.api.PageResponse;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.security.AuthContext;
import com.confhub.mail.model.MailOutboxItem;
import com.confhub.mail.service.MailService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mail")
public class MailInboxController {

    private final MailService mailService;

    public MailInboxController(MailService mailService) {
        this.mailService = mailService;
    }

    /**
     * 演示用公开收件箱：输入邮箱查看该邮箱的模拟邮件。
     * 生产环境应替换为真实邮件服务，并移除此公开接口。
     */
    @GetMapping("/inbox")
    public ApiResponse<PageResponse<MailOutboxItem>> inbox(@RequestParam String email,
                                                           @RequestParam(defaultValue = "1") int page,
                                                           @RequestParam(defaultValue = "20") int size) {
        validateEmail(email);
        validatePage(page, size);
        return ApiResponse.ok(mailService.inbox(email, page, size));
    }

    @GetMapping("/my")
    public ApiResponse<PageResponse<MailOutboxItem>> my(HttpServletRequest request,
                                                        @RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        validatePage(page, size);
        long userId = AuthContext.requireUserId(request);
        return ApiResponse.ok(mailService.myMails(userId, page, size));
    }

    private void validateEmail(String email) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new BusinessException(400, "邮箱格式不正确");
        }
    }

    private void validatePage(int page, int size) {
        if (page < 1) {
            throw new BusinessException(400, "页码必须大于 0");
        }
        if (size < 1 || size > 100) {
            throw new BusinessException(400, "每页数量应为 1-100");
        }
    }
}
