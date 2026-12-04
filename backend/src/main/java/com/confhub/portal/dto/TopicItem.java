package com.confhub.portal.dto;

public record TopicItem(
        long id,
        String name,
        String description,
        long reportCount,
        int displayOrder) {
}
