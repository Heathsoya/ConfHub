package com.confhub.admin.alert.dao;

import com.confhub.admin.alert.dto.AdminAlertItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AdminAlertDao {

    private static final String SQL_LIST_BASE =
            "select id, alert_type, title, content, related_paper_id, is_read, created_at " +
            "from admin_alerts";

    private static final String SQL_COUNT_BASE = "select count(*) from admin_alerts";

    private static final String SQL_MARK_READ =
            "update admin_alerts set is_read = true where id = ?";

    public List<AdminAlertItem> findPage(Connection connection,
                                         boolean unreadOnly,
                                         int limit,
                                         int offset) throws SQLException {
        String sql = SQL_LIST_BASE + (unreadOnly ? " where is_read = false" : "")
                + " order by created_at desc, id desc limit ? offset ?";
        List<AdminAlertItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            statement.setInt(2, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(map(resultSet));
                }
            }
        }
        return items;
    }

    public long count(Connection connection, boolean unreadOnly) throws SQLException {
        String sql = SQL_COUNT_BASE + (unreadOnly ? " where is_read = false" : "");
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    public int markRead(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_MARK_READ)) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    private AdminAlertItem map(ResultSet resultSet) throws SQLException {
        AdminAlertItem item = new AdminAlertItem();
        item.setId(resultSet.getLong("id"));
        item.setAlertType(resultSet.getString("alert_type"));
        item.setTitle(resultSet.getString("title"));
        item.setContent(resultSet.getString("content"));
        long paperId = resultSet.getLong("related_paper_id");
        item.setRelatedPaperId(resultSet.wasNull() ? null : paperId);
        item.setRead(resultSet.getBoolean("is_read"));
        item.setCreatedAt(resultSet.getTimestamp("created_at"));
        return item;
    }
}
