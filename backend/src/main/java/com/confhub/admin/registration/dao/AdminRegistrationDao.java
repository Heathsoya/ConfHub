package com.confhub.admin.registration.dao;

import com.confhub.admin.registration.dto.AdminRegistrationItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AdminRegistrationDao {

    private static final String SQL_BASE =
            "select id, name, email, phone, work_unit, postal_code, attendee_type, remark, " +
            "created_at from attendee_registrations";

    public List<AdminRegistrationItem> findPage(Connection connection,
                                                String query,
                                                String type,
                                                int limit,
                                                int offset) throws SQLException {
        StringBuilder sql = new StringBuilder(SQL_BASE);
        List<Object> parameters = new ArrayList<>();
        appendFilters(sql, parameters, query, type);
        sql.append(" order by created_at desc, id desc limit ? offset ?");
        parameters.add(limit);
        parameters.add(offset);

        List<AdminRegistrationItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(map(resultSet));
                }
            }
        }
        return items;
    }

    public long count(Connection connection, String query, String type) throws SQLException {
        StringBuilder sql = new StringBuilder("select count(*) from attendee_registrations");
        List<Object> parameters = new ArrayList<>();
        appendFilters(sql, parameters, query, type);
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    public List<AdminRegistrationItem> findForExport(Connection connection,
                                                     String query,
                                                     String type) throws SQLException {
        StringBuilder sql = new StringBuilder(SQL_BASE);
        List<Object> parameters = new ArrayList<>();
        appendFilters(sql, parameters, query, type);
        sql.append(" order by created_at desc, id desc");

        List<AdminRegistrationItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(map(resultSet));
                }
            }
        }
        return items;
    }

    private void appendFilters(StringBuilder sql,
                               List<Object> parameters,
                               String query,
                               String type) {
        sql.append(" where 1 = 1");
        if (type != null && !type.isBlank()) {
            sql.append(" and attendee_type = ?");
            parameters.add(type.trim());
        }
        if (query != null && !query.isBlank()) {
            String like = "%" + query.trim() + "%";
            sql.append(" and (name ILIKE ? or email ILIKE ? or work_unit ILIKE ?)");
            parameters.add(like);
            parameters.add(like);
            parameters.add(like);
        }
    }

    private void bind(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int index = 0; index < parameters.size(); index++) {
            statement.setObject(index + 1, parameters.get(index));
        }
    }

    private AdminRegistrationItem map(ResultSet resultSet) throws SQLException {
        return new AdminRegistrationItem(
                resultSet.getLong("id"),
                resultSet.getString("name"),
                resultSet.getString("email"),
                resultSet.getString("phone"),
                resultSet.getString("work_unit"),
                resultSet.getString("postal_code"),
                resultSet.getString("attendee_type"),
                resultSet.getString("remark"),
                resultSet.getTimestamp("created_at"));
    }
}
