package com.confhub.admin.content.dao;

import com.confhub.admin.content.dto.ConferenceUpdateRequest;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;

@Repository
public class AdminContentDao {

    public int updateConference(Connection connection, ConferenceUpdateRequest request)
            throws SQLException {
        String sql = "update conference_info set name = ?, introduction = ?, cfp_text = ?, " +
                "venue = ?, contact_email = ?, contact_phone = ?, " +
                "updated_at = current_timestamp where id = 1";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, request.name().trim());
            statement.setString(2, trimToNull(request.introduction()));
            statement.setString(3, trimToNull(request.cfpText()));
            statement.setString(4, trimToNull(request.venue()));
            statement.setString(5, trimToNull(request.contactEmail()));
            statement.setString(6, trimToNull(request.contactPhone()));
            return statement.executeUpdate();
        }
    }

    public void insertDate(Connection connection,
                           String code,
                           String title,
                           Timestamp startAt,
                           Timestamp endAt,
                           int displayOrder) throws SQLException {
        String sql = "insert into important_dates (code, title, start_at, end_at, display_order) " +
                "values (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            statement.setString(2, title);
            statement.setTimestamp(3, startAt);
            statement.setTimestamp(4, endAt);
            statement.setInt(5, displayOrder);
            statement.executeUpdate();
        }
    }

    public int updateDate(Connection connection,
                          long id,
                          String code,
                          String title,
                          Timestamp startAt,
                          Timestamp endAt,
                          int displayOrder) throws SQLException {
        String sql = "update important_dates set code = ?, title = ?, start_at = ?, " +
                "end_at = ?, display_order = ? where id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, code);
            statement.setString(2, title);
            statement.setTimestamp(3, startAt);
            statement.setTimestamp(4, endAt);
            statement.setInt(5, displayOrder);
            statement.setLong(6, id);
            return statement.executeUpdate();
        }
    }

    public int deleteDate(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "delete from important_dates where id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    public void insertTopic(Connection connection,
                            String name,
                            String description,
                            int reportCount,
                            int displayOrder) throws SQLException {
        String sql = "insert into topics (name, description, report_count, display_order) " +
                "values (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, description);
            statement.setInt(3, reportCount);
            statement.setInt(4, displayOrder);
            statement.executeUpdate();
        }
    }

    public int updateTopic(Connection connection,
                           long id,
                           String name,
                           String description,
                           int reportCount,
                           int displayOrder) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "update topics set name = ?, description = ?, report_count = ?, " +
                        "display_order = ? where id = ?")) {
            statement.setString(1, name);
            statement.setString(2, description);
            statement.setInt(3, reportCount);
            statement.setInt(4, displayOrder);
            statement.setLong(5, id);
            return statement.executeUpdate();
        }
    }

    public int deleteTopic(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "delete from topics where id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    public void insertSchedule(Connection connection,
                               Date itemDate,
                               Time startTime,
                               Time endTime,
                               String title,
                               String itemType,
                               String location,
                               String description,
                               int displayOrder) throws SQLException {
        String sql = "insert into schedule_items (item_date, start_time, end_time, title, " +
                "item_type, location, description, display_order) values (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, itemDate);
            statement.setTime(2, startTime);
            statement.setTime(3, endTime);
            statement.setString(4, title);
            statement.setString(5, itemType);
            statement.setString(6, location);
            statement.setString(7, description);
            statement.setInt(8, displayOrder);
            statement.executeUpdate();
        }
    }

    public int updateSchedule(Connection connection,
                              long id,
                              Date itemDate,
                              Time startTime,
                              Time endTime,
                              String title,
                              String itemType,
                              String location,
                              String description,
                              int displayOrder) throws SQLException {
        String sql = "update schedule_items set item_date = ?, start_time = ?, end_time = ?, " +
                "title = ?, item_type = ?, location = ?, description = ?, " +
                "display_order = ? where id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setDate(1, itemDate);
            statement.setTime(2, startTime);
            statement.setTime(3, endTime);
            statement.setString(4, title);
            statement.setString(5, itemType);
            statement.setString(6, location);
            statement.setString(7, description);
            statement.setInt(8, displayOrder);
            statement.setLong(9, id);
            return statement.executeUpdate();
        }
    }

    public int deleteSchedule(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "delete from schedule_items where id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
