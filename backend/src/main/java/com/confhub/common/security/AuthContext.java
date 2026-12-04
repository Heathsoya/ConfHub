package com.confhub.common.security;

import com.confhub.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;

import java.util.List;

public final class AuthContext {

    public static final String USER_ID_ATTR = "confhub.auth.userId";
    public static final String ROLES_ATTR = "confhub.auth.roles";

    private AuthContext() {
    }

    public static long requireUserId(HttpServletRequest request) {
        Object value = request.getAttribute(USER_ID_ATTR);
        if (value instanceof Long userId) {
            return userId;
        }
        throw new BusinessException(401, "未登录");
    }

    @SuppressWarnings("unchecked")
    public static List<String> roles(HttpServletRequest request) {
        Object value = request.getAttribute(ROLES_ATTR);
        if (value instanceof List<?>) {
            return (List<String>) value;
        }
        return List.of();
    }
}
