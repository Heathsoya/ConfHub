package com.confhub.notification.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.api.PageResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.notification.dto.NotificationItem;
import com.confhub.notification.service.NotificationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<PageResponse<NotificationItem>> list(
            HttpServletRequest request,
            @RequestParam(required = false) Boolean unread,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        long userId = AuthContext.requireUserId(request);
        return ApiResponse.ok(notificationService.list(
                userId, Boolean.TRUE.equals(unread), page, size));
    }

    @GetMapping("/unread-count")
    public ApiResponse<UnreadCount> unreadCount(HttpServletRequest request) {
        long userId = AuthContext.requireUserId(request);
        return ApiResponse.ok(new UnreadCount(notificationService.unreadCount(userId)));
    }

    @PostMapping("/{id}/read")
    public ApiResponse<Void> markRead(HttpServletRequest request, @PathVariable long id) {
        notificationService.markRead(AuthContext.requireUserId(request), id);
        return ApiResponse.ok();
    }

    @PostMapping("/read-all")
    public ApiResponse<Void> markAllRead(HttpServletRequest request) {
        notificationService.markAllRead(AuthContext.requireUserId(request));
        return ApiResponse.ok();
    }

    public record UnreadCount(long unreadCount) {
    }
}
