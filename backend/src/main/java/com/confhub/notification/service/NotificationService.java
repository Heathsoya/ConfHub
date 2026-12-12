package com.confhub.notification.service;

import com.confhub.common.api.PageResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.notification.dao.NotificationDao;
import com.confhub.notification.dto.NotificationItem;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

@Service
public class NotificationService {

    public static final String PAPER_SUBMITTED = "PAPER_SUBMITTED";
    public static final String REVIEW_ASSIGNED = "REVIEW_ASSIGNED";
    public static final String REVIEW_SUBMITTED = "REVIEW_SUBMITTED";
    public static final String REVIEW_RETURNED = "REVIEW_RETURNED";
    public static final String REVISION_REQUESTED = "REVISION_REQUESTED";
    public static final String DECISION = "DECISION";
    public static final String ROUND_PUBLISHED = "ROUND_PUBLISHED";

    public static final String RELATED_PAPER = "PAPER";

    private final JdbcHelper jdbcHelper;
    private final NotificationDao notificationDao;

    public NotificationService(JdbcHelper jdbcHelper, NotificationDao notificationDao) {
        this.jdbcHelper = jdbcHelper;
        this.notificationDao = notificationDao;
    }

    public PageResponse<NotificationItem> list(long userId,
                                               boolean unreadOnly,
                                               int page,
                                               int size) {
        if (page < 1) {
            throw new BusinessException(400, "页码必须大于 0");
        }
        if (size < 1 || size > 100) {
            throw new BusinessException(400, "每页数量应为 1-100");
        }
        return jdbcHelper.withConnection(connection -> {
            long total = notificationDao.countByUser(connection, userId, unreadOnly);
            List<NotificationItem> items = notificationDao.findByUser(
                    connection, userId, unreadOnly, size, (page - 1) * size);
            return PageResponse.of(items, total, page, size);
        });
    }

    public long unreadCount(long userId) {
        return jdbcHelper.withConnection(connection ->
                notificationDao.unreadCount(connection, userId));
    }

    public void markRead(long userId, long id) {
        jdbcHelper.inTransaction(connection -> {
            if (notificationDao.markRead(connection, id, userId) == 0
                    && !notificationDao.existsForUser(connection, id, userId)) {
                throw new BusinessException(404, "通知不存在");
            }
            return null;
        });
    }

    public void markAllRead(long userId) {
        jdbcHelper.inTransaction(connection -> {
            notificationDao.markAllRead(connection, userId);
            return null;
        });
    }

    /**
     * 在业务事务内写一条通知；调用方必须传入同一个 Connection，
     * 保证状态变更和通知同时提交或回滚。
     */
    public void notify(Connection connection,
                       long userId,
                       String type,
                       String title,
                       String content,
                       String relatedType,
                       Long relatedId) throws SQLException {
        notificationDao.insert(connection, userId, type, title, content, relatedType, relatedId);
    }

    public void notifyAdmins(Connection connection,
                             String type,
                             String title,
                             String content,
                             String relatedType,
                             Long relatedId) throws SQLException {
        for (Long adminId : notificationDao.findAdminIds(connection)) {
            notificationDao.insert(connection, adminId, type, title, content, relatedType, relatedId);
        }
    }
}
