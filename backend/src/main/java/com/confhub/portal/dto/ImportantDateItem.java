package com.confhub.portal.dto;

import java.sql.Timestamp;

public record ImportantDateItem(
        long id,
        String code,
        String title,
        Timestamp startAt,
        Timestamp endAt,
        int displayOrder) {
}
