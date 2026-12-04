package com.confhub.auth.service;

import com.confhub.auth.dto.CurrentUserResponse;
import com.confhub.auth.dto.LoginRequest;
import com.confhub.auth.dto.RegisterRequest;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.db.SqlErrors;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.exception.DataAccessException;
import com.confhub.common.security.PasswordService;
import com.confhub.mail.service.MailService;
import com.confhub.user.dao.UserDao;
import com.confhub.user.dao.UserProfileDao;
import com.confhub.user.dao.UserRoleDao;
import com.confhub.user.dto.ProfileResponse;
import com.confhub.user.model.User;
import com.confhub.user.model.UserProfile;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

@Service
public class AuthService {

    private static final String ROLE_AUTHOR = "AUTHOR";

    private final JdbcHelper jdbcHelper;
    private final UserDao userDao;
    private final UserRoleDao userRoleDao;
    private final UserProfileDao userProfileDao;
    private final PasswordService passwordService;
    private final MailService mailService;

    public AuthService(JdbcHelper jdbcHelper,
                       UserDao userDao,
                       UserRoleDao userRoleDao,
                       UserProfileDao userProfileDao,
                       PasswordService passwordService,
                       MailService mailService) {
        this.jdbcHelper = jdbcHelper;
        this.userDao = userDao;
        this.userRoleDao = userRoleDao;
        this.userProfileDao = userProfileDao;
        this.passwordService = passwordService;
        this.mailService = mailService;
    }

    public void register(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        String rawPassword = passwordService.generate();

        try {
            jdbcHelper.inTransaction(connection -> {
                if (userDao.findByEmail(connection, email).isPresent()) {
                    throw new BusinessException(409, "该邮箱已注册");
                }

                long userId = userDao.insert(connection, email, passwordService.hash(rawPassword));
                userRoleDao.insert(connection, userId, ROLE_AUTHOR);
                userProfileDao.insert(connection, userId, null);
                mailService.sendAccountPassword(connection, email, rawPassword, userId, "REGISTER");
                return true;
            });
        } catch (DataAccessException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new BusinessException(409, "该邮箱已注册");
            }
            throw e;
        }
    }

    public CurrentUserResponse authenticate(LoginRequest request) {
        String email = normalizeEmail(request.getEmail());

        return jdbcHelper.withConnection(connection -> {
            User user = userDao.findByEmail(connection, email).orElse(null);
            if (user == null || !user.isEnabled()
                    || !passwordService.matches(request.getPassword(), user.getPasswordHash())) {
                throw new BusinessException(401, "邮箱或密码错误");
            }
            return buildCurrentUser(connection, user);
        });
    }

    public CurrentUserResponse me(long userId) {
        return jdbcHelper.withConnection(connection -> {
            User user = userDao.findById(connection, userId).orElse(null);
            if (user == null || !user.isEnabled()) {
                throw new BusinessException(401, "登录已失效");
            }
            return buildCurrentUser(connection, user);
        });
    }

    private CurrentUserResponse buildCurrentUser(Connection connection, User user) throws SQLException {
        List<String> roles = userRoleDao.findRoles(connection, user.getId());
        UserProfile profile = userProfileDao.findByUserId(connection, user.getId()).orElse(null);

        CurrentUserResponse response = new CurrentUserResponse();
        response.setId(user.getId());
        response.setEmail(user.getEmail());
        response.setRoles(roles);
        response.setProfile(profile == null ? null : ProfileResponse.from(profile));
        return response;
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
