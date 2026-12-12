package com.confhub.notification.dao;

import com.confhub.notification.dto.NotificationItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
public class NotificationDao {

    private static final String COLUMNS =
            "id, user_id, type, title, content, related_type, related_id, " +
                    "is_read, created_at, read_at";

    public long insert(Connection connection,
                       long userId,
                       String type,
                       String title,
                       String content,
                       String relatedType,
                       Long relatedId) throws SQLException {
        String sql = "insert into notifications " +
                "(user_id, type, title, content, related_type, related_id) " +
                "values (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, type);
            statement.setString(3, title);
            statement.setString(4, content);
            statement.setString(5, relatedType);
            if (relatedId == null) {
                statement.setNull(6, java.sql.Types.BIGINT);
            } else {
                statement.setLong(6, relatedId);
            }
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("通知写入后未返回主键");
    }

    public List<NotificationItem> findByUser(Connection connection,
                                             long userId,
                                             boolean unreadOnly,
                                             int limit,
                                             int offset) throws SQLException {
        String sql = "select " + COLUMNS + " from notifications " +
                "where user_id = ?" + (unreadOnly ? " and is_read = false" : "") +
                " order by created_at desc, id desc limit ? offset ?";
        List<NotificationItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setInt(2, limit);
            statement.setInt(3, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(map(resultSet));
                }
            }
        }
        return items;
    }

    public long countByUser(Connection connection, long userId, boolean unreadOnly)
            throws SQLException {
        String sql = "select count(*) from notifications where user_id = ?" +
                (unreadOnly ? " and is_read = false" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    public long unreadCount(Connection connection, long userId) throws SQLException {
        return countByUser(connection, userId, true);
    }

    public int markRead(Connection connection, long id, long userId) throws SQLException {
        String sql = "update notifications set is_read = true, read_at = current_timestamp " +
                "where id = ? and user_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            return statement.executeUpdate();
        }
    }

    public boolean existsForUser(Connection connection, long id, long userId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "select 1 from notifications where id = ? and user_id = ?")) {
            statement.setLong(1, id);
            statement.setLong(2, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public int markAllRead(Connection connection, long userId) throws SQLException {
        String sql = "update notifications set is_read = true, read_at = current_timestamp " +
                "where user_id = ? and is_read = false";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            return statement.executeUpdate();
        }
    }

    public List<Long> findAdminIds(Connection connection) throws SQLException {
        String sql = "select u.id from users u " +
                "join user_roles r on r.user_id = u.id " +
                "where r.role = 'ADMIN' and u.enabled = true order by u.id";
        List<Long> ids = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                ids.add(resultSet.getLong(1));
            }
        }
        return ids;
    }

    private NotificationItem map(ResultSet resultSet) throws SQLException {
        long relatedId = resultSet.getLong("related_id");
        Long related = resultSet.wasNull() ? null : relatedId;
        return new NotificationItem(
                resultSet.getLong("id"),
                resultSet.getLong("user_id"),
                resultSet.getString("type"),
                resultSet.getString("title"),
                resultSet.getString("content"),
                resultSet.getString("related_type"),
                related,
                resultSet.getBoolean("is_read"),
                resultSet.getTimestamp("created_at"),
                resultSet.getTimestamp("read_at"));
    }
}
