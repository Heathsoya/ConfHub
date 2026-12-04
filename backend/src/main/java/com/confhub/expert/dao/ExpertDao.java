package com.confhub.expert.dao;

import com.confhub.expert.dto.ExpertListItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ExpertDao {

    private static final String SQL_INSERT =
            "insert into experts (user_id, expert_type, name, display_order) values (?, ?, ?, ?)";

    private static final String SQL_EXISTS_BY_USER =
            "select 1 from experts where user_id = ?";

    private static final String SQL_FIND_KEYNOTES =
            "select e.id as expert_id, e.user_id, u.email, " +
            "coalesce(up.real_name, e.name, u.email) as real_name, " +
            "coalesce(up.work_unit, '') as work_unit, e.display_order " +
            "from experts e " +
            "join users u on u.id = e.user_id " +
            "left join user_profiles up on up.user_id = u.id " +
            "where e.expert_type = 'KEYNOTE' " +
            "order by e.display_order, e.id";

    public long insert(Connection connection, long userId, String expertType, String name, int displayOrder)
            throws SQLException {
        try (PreparedStatement statement =
                     connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, expertType);
            statement.setString(3, name);
            statement.setInt(4, displayOrder);
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getLong(1);
                }
            }
        }
        throw new SQLException("创建专家后未返回主键");
    }

    public boolean existsByUserId(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_EXISTS_BY_USER)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public List<ExpertListItem> findKeynotes(Connection connection) throws SQLException {
        List<ExpertListItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_KEYNOTES);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                ExpertListItem item = new ExpertListItem();
                item.setExpertId(resultSet.getLong("expert_id"));
                item.setUserId(resultSet.getLong("user_id"));
                item.setEmail(resultSet.getString("email"));
                item.setRealName(resultSet.getString("real_name"));
                item.setWorkUnit(resultSet.getString("work_unit"));
                item.setDisplayOrder(resultSet.getInt("display_order"));
                items.add(item);
            }
        }
        return items;
    }
}
