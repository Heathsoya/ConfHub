package com.confhub.admin;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.security.PasswordService;
import com.confhub.user.dao.UserDao;
import com.confhub.user.dao.UserProfileDao;
import com.confhub.user.dao.UserRoleDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AdminInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);
    private static final String ADMIN_ROLE = "ADMIN";

    private final JdbcHelper jdbcHelper;
    private final UserDao userDao;
    private final UserRoleDao userRoleDao;
    private final UserProfileDao userProfileDao;
    private final PasswordService passwordService;
    private final String adminEmail;
    private final String adminPassword;

    public AdminInitializer(JdbcHelper jdbcHelper,
                            UserDao userDao,
                            UserRoleDao userRoleDao,
                            UserProfileDao userProfileDao,
                            PasswordService passwordService,
                            @Value("${app.admin.email:admin@confhub.local}") String adminEmail,
                            @Value("${app.admin.password}") String adminPassword) {
        if (adminEmail == null || adminEmail.isBlank()) {
            throw new IllegalStateException("app.admin.email 未配置");
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            throw new IllegalStateException("app.admin.password 未配置");
        }
        this.jdbcHelper = jdbcHelper;
        this.userDao = userDao;
        this.userRoleDao = userRoleDao;
        this.userProfileDao = userProfileDao;
        this.passwordService = passwordService;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        String email = adminEmail.trim().toLowerCase();

        boolean created = jdbcHelper.inTransaction(connection -> {
            if (userRoleDao.countUsersWithRole(connection, ADMIN_ROLE) > 0) {
                return false;
            }
            if (userDao.findByEmail(connection, email).isPresent()) {
                throw new IllegalStateException("管理员邮箱已被非管理员账号占用: " + email);
            }

            long userId = userDao.insert(connection, email, passwordService.hash(adminPassword));
            userRoleDao.insert(connection, userId, ADMIN_ROLE);
            userProfileDao.insert(connection, userId, "系统管理员");
            return true;
        });

        if (created) {
            log.warn("已创建初始管理员账号: {}，请登录后修改密码", email);
        }
    }
}
