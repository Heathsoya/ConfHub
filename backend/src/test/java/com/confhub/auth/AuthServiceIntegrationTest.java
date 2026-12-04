package com.confhub.auth;

import com.confhub.auth.dto.CurrentUserResponse;
import com.confhub.auth.dto.LoginRequest;
import com.confhub.auth.dto.RegisterRequest;
import com.confhub.auth.service.AuthService;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.user.dto.ProfileResponse;
import com.confhub.user.dto.ProfileUpdateRequest;
import com.confhub.user.service.ProfileService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

@SpringBootTest
@ActiveProfiles("test")
class AuthServiceIntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private ProfileService profileService;

    @Autowired
    private JdbcHelper jdbcHelper;

    private final String email = "test_" + UUID.randomUUID() + "@example.com";

    @AfterEach
    void cleanup() {
        jdbcHelper.withConnection(connection -> {
            try (PreparedStatement mail = connection.prepareStatement(
                    "delete from mail_outbox where to_email = ?")) {
                mail.setString(1, email);
                mail.executeUpdate();
            }
            try (PreparedStatement users = connection.prepareStatement(
                    "delete from users where email = ?")) {
                users.setString(1, email);
                users.executeUpdate();
            }
            return null;
        });
    }

    @Test
    void registerCreatesAccountRoleProfileAndMail() {
        register(email);

        String content = findLatestMailContent(email);
        String password = extractPassword(content);
        assertEquals(12, password.length());

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(email);
        loginRequest.setPassword(password);

        CurrentUserResponse user = authService.authenticate(loginRequest);
        assertEquals(email, user.getEmail());
        assertTrue(user.getRoles().contains("AUTHOR"));

        ProfileUpdateRequest profile = new ProfileUpdateRequest();
        profile.setRealName("测试作者");
        profile.setGender("MALE");
        profile.setEducation("硕士");
        profile.setTitle("研究生");
        profile.setPhone("13800000000");
        profile.setWorkUnit("XX大学ZZ学院");
        profile.setPostalCode("510000");

        ProfileResponse updated = profileService.update(user.getId(), profile);
        assertEquals("测试作者", updated.getRealName());
        assertEquals("XX大学ZZ学院", updated.getWorkUnit());
    }

    @Test
    void duplicateEmailIsRejected() {
        register(email);

        BusinessException exception = assertThrows(BusinessException.class, () -> register(email));
        assertEquals(409, exception.getCode());
    }

    @Test
    void wrongPasswordIsRejected() {
        register(email);

        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setEmail(email);
        loginRequest.setPassword("Wrong@123456");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.authenticate(loginRequest));
        assertEquals(401, exception.getCode());
    }

    private void register(String targetEmail) {
        RegisterRequest request = new RegisterRequest();
        request.setEmail(targetEmail);
        authService.register(request);
    }

    private String findLatestMailContent(String targetEmail) {
        return jdbcHelper.withConnection(connection -> {
            try (PreparedStatement statement = connection.prepareStatement(
                    "select content from mail_outbox where to_email = ? order by id desc limit 1")) {
                statement.setString(1, targetEmail);
                try (ResultSet resultSet = statement.executeQuery()) {
                    if (!resultSet.next()) {
                        fail("没有找到模拟邮件");
                    }
                    return resultSet.getString(1);
                }
            }
        });
    }

    private String extractPassword(String content) {
        for (String line : content.split("\\R")) {
            if (line.startsWith("初始密码：")) {
                return line.substring("初始密码：".length()).trim();
            }
        }
        fail("邮件中没有初始密码");
        return "";
    }
}
