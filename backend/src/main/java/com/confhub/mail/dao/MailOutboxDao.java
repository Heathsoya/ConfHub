package com.confhub.mail.dao;

import com.confhub.mail.model.MailOutboxItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

@Repository
public class MailOutboxDao {

    private static final String SQL_INSERT =
            "insert into mail_outbox (to_email, subject, content, mail_type, related_user_id) " +
            "values (?, ?, ?, ?, ?)";

    private static final String SQL_FIND_PAGE =
            "select id, to_email, subject, content, mail_type, status, created_at " +
            "from mail_outbox order by created_at desc, id desc limit ? offset ?";

    private static final String SQL_COUNT = "select count(*) from mail_outbox";

    private static final String SQL_FIND_BY_RECIPIENT =
            "select id, to_email, subject, content, mail_type, status, created_at " +
            "from mail_outbox where to_email = ? " +
            "order by created_at desc, id desc limit ? offset ?";

    private static final String SQL_COUNT_BY_RECIPIENT =
            "select count(*) from mail_outbox where to_email = ?";

    public void insert(Connection connection,
                       String toEmail,
                       String subject,
                       String content,
                       String mailType,
                       Long relatedUserId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setString(1, toEmail);
            statement.setString(2, subject);
            statement.setString(3, content);
            statement.setString(4, mailType);
            if (relatedUserId == null) {
                statement.setNull(5, Types.BIGINT);
            } else {
                statement.setLong(5, relatedUserId);
            }
            statement.executeUpdate();
        }
    }

    public List<MailOutboxItem> findPage(Connection connection, int limit, int offset) throws SQLException {
        List<MailOutboxItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_PAGE)) {
            statement.setInt(1, limit);
            statement.setInt(2, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(mapItem(resultSet));
                }
            }
        }
        return items;
    }

    public long count(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COUNT);
             ResultSet resultSet = statement.executeQuery()) {
            resultSet.next();
            return resultSet.getLong(1);
        }
    }

    public List<MailOutboxItem> findByRecipient(Connection connection,
                                                String email,
                                                int limit,
                                                int offset) throws SQLException {
        List<MailOutboxItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_RECIPIENT)) {
            statement.setString(1, email);
            statement.setInt(2, limit);
            statement.setInt(3, offset);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(mapItem(resultSet));
                }
            }
        }
        return items;
    }

    public long countByRecipient(Connection connection, String email) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COUNT_BY_RECIPIENT)) {
            statement.setString(1, email);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    private MailOutboxItem mapItem(ResultSet resultSet) throws SQLException {
        MailOutboxItem item = new MailOutboxItem();
        item.setId(resultSet.getLong("id"));
        item.setToEmail(resultSet.getString("to_email"));
        item.setSubject(resultSet.getString("subject"));
        item.setContent(resultSet.getString("content"));
        item.setMailType(resultSet.getString("mail_type"));
        item.setStatus(resultSet.getString("status"));
        item.setCreatedAt(resultSet.getTimestamp("created_at"));
        return item;
    }
}
