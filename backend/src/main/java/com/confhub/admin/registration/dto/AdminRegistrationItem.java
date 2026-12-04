package com.confhub.admin.registration.dto;

import java.sql.Timestamp;

public record AdminRegistrationItem(
        long id,
        String name,
        String email,
        String phone,
        String workUnit,
        String postalCode,
        String attendeeType,
        String remark,
        Timestamp createdAt) {
}
