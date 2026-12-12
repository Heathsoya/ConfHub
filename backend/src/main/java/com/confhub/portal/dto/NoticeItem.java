package com.confhub.portal.dto;

import java.sql.Timestamp;

public record NoticeItem(
        long id,
        String title,
        String content,
        String publisher,
        boolean urgent,
        Timestamp validFrom,
        Timestamp validUntil,
        String pdfUrl,
        Timestamp createdAt,
        Timestamp updatedAt) {
}
