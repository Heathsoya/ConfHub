package com.confhub.notification.dto;

import java.sql.Timestamp;

/**
 * 站内通知列表项；read 对应 is_read，避免前端再转换字段名。
 */
public record NotificationItem(
        long id,
        long userId,
        String type,
        String title,
        String content,
        String relatedType,
        Long relatedId,
        boolean read,
        Timestamp createdAt,
        Timestamp readAt) {
}
