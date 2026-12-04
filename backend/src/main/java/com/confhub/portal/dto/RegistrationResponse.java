package com.confhub.portal.dto;

import java.sql.Timestamp;

public record RegistrationResponse(long id, String email, Timestamp createdAt) {
}
