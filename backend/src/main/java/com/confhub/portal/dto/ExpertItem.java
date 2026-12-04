package com.confhub.portal.dto;

public record ExpertItem(
        long id,
        String expertType,
        String name,
        String gender,
        String workUnit,
        String address,
        String postalCode,
        String personalWebsite,
        String bio,
        String photoUrl,
        int displayOrder) {
}
