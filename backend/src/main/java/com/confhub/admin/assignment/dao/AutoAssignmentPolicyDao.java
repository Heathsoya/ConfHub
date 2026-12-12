package com.confhub.admin.assignment.dao;

import com.confhub.admin.assignment.model.AutoAssignmentPolicy;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;

@Repository
public class AutoAssignmentPolicyDao {

    private static final String SQL_FIND =
            "select enabled, interval_minutes, required_reviewers, auto_publish, " +
            "last_run_at, updated_by, updated_at from auto_assignment_policy where id = 1";

    private static final String SQL_UPDATE =
            "update auto_assignment_policy set enabled = ?, interval_minutes = ?, " +
            "required_reviewers = ?, auto_publish = ?, updated_by = ?, " +
            "updated_at = current_timestamp where id = 1";

    private static final String SQL_TOUCH_RUN =
            "update auto_assignment_policy set last_run_at = ? where id = 1";

    private static final String SQL_FIRST_ADMIN =
            "select u.id from users u join user_roles r on r.user_id = u.id " +
            "where r.role = 'ADMIN' and u.enabled = true order by u.id limit 1";

    public Optional<AutoAssignmentPolicy> find(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND);
             ResultSet resultSet = statement.executeQuery()) {
            if (!resultSet.next()) {
                return Optional.empty();
            }
            AutoAssignmentPolicy policy = new AutoAssignmentPolicy();
            policy.setEnabled(resultSet.getBoolean("enabled"));
            policy.setIntervalMinutes(resultSet.getInt("interval_minutes"));
            policy.setRequiredReviewers(resultSet.getInt("required_reviewers"));
            policy.setAutoPublish(resultSet.getBoolean("auto_publish"));
            policy.setLastRunAt(resultSet.getTimestamp("last_run_at"));
            long updatedBy = resultSet.getLong("updated_by");
            policy.setUpdatedBy(resultSet.wasNull() ? null : updatedBy);
            policy.setUpdatedAt(resultSet.getTimestamp("updated_at"));
            return Optional.of(policy);
        }
    }

    public void update(Connection connection,
                       boolean enabled,
                       int intervalMinutes,
                       int requiredReviewers,
                       boolean autoPublish,
                       long updatedBy) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE)) {
            statement.setBoolean(1, enabled);
            statement.setInt(2, intervalMinutes);
            statement.setInt(3, requiredReviewers);
            statement.setBoolean(4, autoPublish);
            statement.setLong(5, updatedBy);
            statement.executeUpdate();
        }
    }

    public void touchLastRun(Connection connection, Timestamp lastRunAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_TOUCH_RUN)) {
            statement.setTimestamp(1, lastRunAt);
            statement.executeUpdate();
        }
    }

    public Optional<Long> findFirstAdminId(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIRST_ADMIN);
             ResultSet resultSet = statement.executeQuery()) {
            return resultSet.next()
                    ? Optional.of(resultSet.getLong(1))
                    : Optional.empty();
        }
    }
}
