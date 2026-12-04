package com.confhub.portal.dto;

public record ScheduleItem(
        long id,
        String itemDate,
        String startTime,
        String endTime,
        String title,
        String itemType,
        String location,
        String description,
        int displayOrder) {
}
