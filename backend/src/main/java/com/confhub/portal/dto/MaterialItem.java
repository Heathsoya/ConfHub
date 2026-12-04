package com.confhub.portal.dto;

import java.sql.Timestamp;

public record MaterialItem(
        long id,
        String title,
        String description,
        String fileName,
        long fileSize,
        Timestamp uploadedAt,
        int displayOrder,
        String downloadUrl) {
}
