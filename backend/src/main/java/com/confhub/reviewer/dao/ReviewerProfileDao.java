package com.confhub.reviewer.dao;

import com.confhub.reviewer.model.ReviewerProfile;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

@Repository
public class ReviewerProfileDao {

    private static final String SQL_INSERT =
            "insert into reviewer_profiles (user_id, max_papers, available) values (?, ?, ?)";
    private static final String SQL_FIND_BY_USER =
            "select user_id, max_papers, available from reviewer_profiles where user_id = ?";
    private static final String SQL_UPDATE_AVAILABILITY =
            "update reviewer_profiles set available = ? where user_id = ?";

    public void insert(Connection connection, long userId, int maxPapers, boolean available) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, userId);
            statement.setInt(2, maxPapers);
            statement.setBoolean(3, available);
            statement.executeUpdate();
        }
    }

    public Optional<ReviewerProfile> findByUserId(Connection connection, long userId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_USER)) {
            statement.setLong(1, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                ReviewerProfile profile = new ReviewerProfile();
                profile.setUserId(resultSet.getLong("user_id"));
                profile.setMaxPapers(resultSet.getInt("max_papers"));
                profile.setAvailable(resultSet.getBoolean("available"));
                return Optional.of(profile);
            }
        }
    }

    public void updateAvailability(Connection connection, long userId, boolean available) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_AVAILABILITY)) {
            statement.setBoolean(1, available);
            statement.setLong(2, userId);
            statement.executeUpdate();
        }
    }
}
