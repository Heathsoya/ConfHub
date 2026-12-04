package com.confhub.user.dao;

import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class UserRoleDao {

    private static final String SQL_INSERT =
            "insert into user_roles (user_id, role) values (?, ?)";

    private static final String SQL_FIND_ROLES =
            "select role from user_roles where user_id = ? order by role";

    private static final String SQL_COUNT_BY_ROLE =
            "select count(*) from user_roles where role = ?";

    public void insert(Connection connection, long userId, String role) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, userId);
            statement.setString(2, role);
            statement.executeUpdate();
        }
    }

    public List<String> findRoles(Connection connection, long userId) throws SQLException {
        List<String> roles = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_ROLES)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    roles.add(resultSet.getString("role"));
                }
            }
        }
        return roles;
    }

    public long countUsersWithRole(Connection connection, String role) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COUNT_BY_ROLE)) {
            statement.setString(1, role);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }
}
