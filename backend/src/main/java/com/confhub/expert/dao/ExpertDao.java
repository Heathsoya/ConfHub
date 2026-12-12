package com.confhub.expert.dao;

import com.confhub.expert.dto.ExpertListItem;
import com.confhub.user.model.UserProfile;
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

    private static final String SQL_INSERT_FULL =
            "insert into experts (user_id, expert_type, name, gender, work_unit, address, " +
            "postal_code, personal_website, bio, photo_path, display_order) " +
            "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_SYNC_PROFILE =
            "update experts set name = coalesce(?, name), gender = coalesce(?, gender), " +
            "work_unit = coalesce(?, work_unit), address = coalesce(?, address), " +
            "postal_code = coalesce(?, postal_code), " +
            "personal_website = coalesce(?, personal_website), " +
            "bio = coalesce(?, bio), photo_path = coalesce(?, photo_path) " +
            "where user_id = ?";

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

    public long insertFull(Connection connection,
                           long userId,
                           String expertType,
                           String name,
                           String gender,
                           String workUnit,
                           String address,
                           String postalCode,
                           String personalWebsite,
                           String bio,
                           String photoPath,
                           int displayOrder) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                SQL_INSERT_FULL, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, userId);
            statement.setString(2, expertType);
            statement.setString(3, name);
            statement.setString(4, gender);
            statement.setString(5, workUnit);
            statement.setString(6, address);
            statement.setString(7, postalCode);
            statement.setString(8, personalWebsite);
            statement.setString(9, bio);
            statement.setString(10, photoPath);
            statement.setInt(11, displayOrder);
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

    /**
     * 报告专家登录修改个人资料后，把可公开展示的字段同步到 experts 记录。
     * 只更新有值的字段，避免把未填写的资料覆盖成空。
     */
    public int syncFromProfile(Connection connection, UserProfile profile) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_SYNC_PROFILE)) {
            statement.setString(1, profile.getRealName());
            statement.setString(2, profile.getGender());
            statement.setString(3, profile.getWorkUnit());
            statement.setString(4, profile.getAddress());
            statement.setString(5, profile.getPostalCode());
            statement.setString(6, profile.getPersonalWebsite());
            statement.setString(7, profile.getBio());
            statement.setString(8, profile.getPhotoPath());
            statement.setLong(9, profile.getUserId());
            return statement.executeUpdate();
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
