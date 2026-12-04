package com.confhub.mail.service;

import com.confhub.common.api.PageResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.mail.dao.MailOutboxDao;
import com.confhub.mail.model.MailOutboxItem;
import com.confhub.user.dao.UserDao;
import com.confhub.user.model.User;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;

@Service
public class MailService {

    private final JdbcHelper jdbcHelper;
    private final MailOutboxDao mailOutboxDao;
    private final UserDao userDao;

    public MailService(JdbcHelper jdbcHelper, MailOutboxDao mailOutboxDao, UserDao userDao) {
        this.jdbcHelper = jdbcHelper;
        this.mailOutboxDao = mailOutboxDao;
        this.userDao = userDao;
    }

    /**
     * 在调用方的事务中写入一封账号密码通知邮件。
     * 不在这里开事务，保证账号创建和邮件写入同时成功或同时回滚。
     */
    public void sendAccountPassword(Connection connection,
                                    String toEmail,
                                    String rawPassword,
                                    long relatedUserId,
                                    String mailType) throws SQLException {
        String subject = "ConfHub 账号创建通知";
        String content = "您好！\n\n您的 ConfHub 账号已创建。\n登录邮箱：" + toEmail
                + "\n初始密码：" + rawPassword
                + "\n请登录后尽快修改密码。\n\n（本邮件由系统模拟发送）";
        mailOutboxDao.insert(connection, toEmail, subject, content, mailType, relatedUserId);
    }

    public PageResponse<MailOutboxItem> list(int page, int size) {
        return jdbcHelper.withConnection(connection -> {
            long total = mailOutboxDao.count(connection);
            List<MailOutboxItem> items =
                    mailOutboxDao.findPage(connection, size, (page - 1) * size);
            return PageResponse.of(items, total, page, size);
        });
    }

    /**
     * 演示用模拟收件箱：按邮箱查询邮件。
     * 公开页面只能用于本地演示，生产环境应替换为真实邮件服务。
     */
    public PageResponse<MailOutboxItem> inbox(String email, int page, int size) {
        String normalized = normalizeEmail(email);
        return jdbcHelper.withConnection(connection -> {
            long total = mailOutboxDao.countByRecipient(connection, normalized);
            List<MailOutboxItem> items =
                    mailOutboxDao.findByRecipient(connection, normalized, size, (page - 1) * size);
            return PageResponse.of(items, total, page, size);
        });
    }

    /**
     * 登录后查看发给自己的邮件。邮箱从 Session 对应的用户记录读取，
     * 不接受前端传入的其他邮箱，避免越权查看。
     */
    public PageResponse<MailOutboxItem> myMails(long userId, int page, int size) {
        return jdbcHelper.withConnection(connection -> {
            User user = userDao.findById(connection, userId)
                    .orElseThrow(() -> new BusinessException(401, "登录已失效"));
            long total = mailOutboxDao.countByRecipient(connection, user.getEmail());
            List<MailOutboxItem> items =
                    mailOutboxDao.findByRecipient(connection, user.getEmail(), size, (page - 1) * size);
            return PageResponse.of(items, total, page, size);
        });
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
