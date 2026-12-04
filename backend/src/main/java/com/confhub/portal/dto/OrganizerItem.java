package com.confhub.portal.dto;

public record OrganizerItem(
        long id,
        String name,
        String organizerType,
        String logoUrl,
        String websiteUrl,
        int displayOrder) {
}
