package com.confhub.portal.dto;

import java.sql.Timestamp;

public record ReportItem(
        long id,
        String title,
        String summary,
        String reportType,
        Long topicId,
        String topicName,
        Long expertId,
        String expertName,
        String expertPhotoUrl,
        Timestamp startAt,
        Timestamp endAt,
        String location,
        String pptUrl,
        int displayOrder) {
}
