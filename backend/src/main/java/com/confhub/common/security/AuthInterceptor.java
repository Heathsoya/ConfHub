package com.confhub.common.security;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.user.dao.UserRoleDao;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(AuthInterceptor.class);

    private final JdbcHelper jdbcHelper;
    private final UserRoleDao userRoleDao;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JdbcHelper jdbcHelper, UserRoleDao userRoleDao, ObjectMapper objectMapper) {
        this.jdbcHelper = jdbcHelper;
        this.userRoleDao = userRoleDao;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        HttpSession session = request.getSession(false);
        Object userIdValue = session == null ? null : session.getAttribute(SessionKeys.USER_ID);
        if (!(userIdValue instanceof Long userId)) {
            writeError(response, 401, "未登录");
            return false;
        }

        List<String> roles;
        try {
            roles = jdbcHelper.withConnection(connection -> userRoleDao.findRoles(connection, userId));
        } catch (RuntimeException e) {
            log.error("加载用户角色失败: userId={}", userId, e);
            writeError(response, 500, "服务器内部错误");
            return false;
        }

        request.setAttribute(AuthContext.USER_ID_ATTR, userId);
        request.setAttribute(AuthContext.ROLES_ATTR, roles);

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null && Arrays.stream(requireRole.value()).noneMatch(roles::contains)) {
            writeError(response, 403, "无权限");
            return false;
        }

        return true;
    }

    private void writeError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiResponse.error(status, message));
    }
}
