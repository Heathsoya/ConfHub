package com.confhub.user.dao;

import com.confhub.user.model.UserProfile;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Optional;

@Repository
public class UserProfileDao {

    private static final String SQL_INSERT =
            "insert into user_profiles (user_id, real_name) values (?, ?)";

    private static final String SQL_INSERT_FULL =
            "insert into user_profiles (user_id, real_name, name_pinyin, gender, education, title, phone, " +
            "work_unit, postal_code, address, personal_website, bio, photo_path) " +
            "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_FIND_BY_USER =
            "select user_id, real_name, name_pinyin, gender, education, title, phone, " +
            "work_unit, postal_code, address, personal_website, bio, photo_path " +
            "from user_profiles where user_id = ?";

    private static final String SQL_UPDATE =
            "update user_profiles set real_name = ?, name_pinyin = ?, gender = ?, education = ?, " +
            "title = ?, phone = ?, work_unit = ?, postal_code = ?, address = ?, " +
            "personal_website = ?, bio = ?, photo_path = ? where user_id = ?";

    public void insert(Connection connection, long userId, String realName) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, userId);
            if (realName == null) {
                statement.setNull(2, Types.VARCHAR);
            } else {
                statement.setString(2, realName);
            }
            statement.executeUpdate();
        }
    }

    public void insertFull(Connection connection, UserProfile profile) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT_FULL)) {
            statement.setLong(1, profile.getUserId());
            statement.setString(2, profile.getRealName());
            statement.setString(3, profile.getNamePinyin());
            statement.setString(4, profile.getGender());
            statement.setString(5, profile.getEducation());
            statement.setString(6, profile.getTitle());
            statement.setString(7, profile.getPhone());
            statement.setString(8, profile.getWorkUnit());
            statement.setString(9, profile.getPostalCode());
            statement.setString(10, profile.getAddress());
            statement.setString(11, profile.getPersonalWebsite());
            statement.setString(12, profile.getBio());
            statement.setString(13, profile.getPhotoPath());
            statement.executeUpdate();
        }
    }

    public Optional<UserProfile> findByUserId(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_USER)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapProfile(resultSet));
            }
        }
    }

    public void update(Connection connection, UserProfile profile) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE)) {
            statement.setString(1, profile.getRealName());
            statement.setString(2, profile.getNamePinyin());
            statement.setString(3, profile.getGender());
            statement.setString(4, profile.getEducation());
            statement.setString(5, profile.getTitle());
            statement.setString(6, profile.getPhone());
            statement.setString(7, profile.getWorkUnit());
            statement.setString(8, profile.getPostalCode());
            statement.setString(9, profile.getAddress());
            statement.setString(10, profile.getPersonalWebsite());
            statement.setString(11, profile.getBio());
            statement.setString(12, profile.getPhotoPath());
            statement.setLong(13, profile.getUserId());
            statement.executeUpdate();
        }
    }

    private UserProfile mapProfile(ResultSet resultSet) throws SQLException {
        UserProfile profile = new UserProfile();
        profile.setUserId(resultSet.getLong("user_id"));
        profile.setRealName(resultSet.getString("real_name"));
        profile.setNamePinyin(resultSet.getString("name_pinyin"));
        profile.setGender(resultSet.getString("gender"));
        profile.setEducation(resultSet.getString("education"));
        profile.setTitle(resultSet.getString("title"));
        profile.setPhone(resultSet.getString("phone"));
        profile.setWorkUnit(resultSet.getString("work_unit"));
        profile.setPostalCode(resultSet.getString("postal_code"));
        profile.setAddress(resultSet.getString("address"));
        profile.setPersonalWebsite(resultSet.getString("personal_website"));
        profile.setBio(resultSet.getString("bio"));
        profile.setPhotoPath(resultSet.getString("photo_path"));
        return profile;
    }
}
