package com.confhub.admin.content.dao;

import com.confhub.portal.dto.NoticeItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 带附件的会议内容：通知、主办/协办、资料、报告、专家。
 */
@Repository
public class AdminContentFileDao {

    public List<NoticeItem> findAllNotices(Connection connection) throws SQLException {
        String sql = "select id, title, content, publisher, is_urgent, valid_from, valid_until, " +
                "pdf_path, created_at, updated_at from notices order by created_at desc, id desc";
        List<NoticeItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                long id = resultSet.getLong("id");
                items.add(new NoticeItem(
                        id,
                        resultSet.getString("title"),
                        resultSet.getString("content"),
                        resultSet.getString("publisher"),
                        resultSet.getBoolean("is_urgent"),
                        resultSet.getTimestamp("valid_from"),
                        resultSet.getTimestamp("valid_until"),
                        resultSet.getString("pdf_path") == null
                                ? null : "/api/public/notices/" + id + "/pdf",
                        resultSet.getTimestamp("created_at"),
                        resultSet.getTimestamp("updated_at")));
            }
        }
        return items;
    }

    public void insertNotice(Connection connection,
                             String title,
                             String content,
                             String publisher,
                             boolean urgent,
                             Timestamp validFrom,
                             Timestamp validUntil,
                             String pdfName,
                             String pdfPath) throws SQLException {
        String sql = "insert into notices (title, content, publisher, is_urgent, valid_from, " +
                "valid_until, pdf_name, pdf_path) values (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            statement.setString(2, content);
            statement.setString(3, publisher);
            statement.setBoolean(4, urgent);
            statement.setTimestamp(5, validFrom);
            statement.setTimestamp(6, validUntil);
            statement.setString(7, pdfName);
            statement.setString(8, pdfPath);
            statement.executeUpdate();
        }
    }

    public int updateNotice(Connection connection,
                            long id,
                            String title,
                            String content,
                            String publisher,
                            boolean urgent,
                            Timestamp validFrom,
                            Timestamp validUntil,
                            String pdfName,
                            String pdfPath) throws SQLException {
        String sql = "update notices set title = ?, content = ?, publisher = ?, is_urgent = ?, " +
                "valid_from = ?, valid_until = ?, pdf_name = ?, pdf_path = ?, " +
                "updated_at = current_timestamp where id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            statement.setString(2, content);
            statement.setString(3, publisher);
            statement.setBoolean(4, urgent);
            statement.setTimestamp(5, validFrom);
            statement.setTimestamp(6, validUntil);
            statement.setString(7, pdfName);
            statement.setString(8, pdfPath);
            statement.setLong(9, id);
            return statement.executeUpdate();
        }
    }

    public int deleteNotice(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "delete from notices where id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    public void insertOrganizer(Connection connection,
                                String name,
                                String type,
                                String websiteUrl,
                                int displayOrder,
                                String logoPath) throws SQLException {
        String sql = "insert into organizers (name, organizer_type, logo_path, website_url, " +
                "display_order) values (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, type);
            statement.setString(3, logoPath);
            statement.setString(4, websiteUrl);
            statement.setInt(5, displayOrder);
            statement.executeUpdate();
        }
    }

    public int updateOrganizer(Connection connection,
                               long id,
                               String name,
                               String type,
                               String websiteUrl,
                               int displayOrder,
                               String logoPath) throws SQLException {
        String sql = "update organizers set name = ?, organizer_type = ?, logo_path = ?, " +
                "website_url = ?, display_order = ? where id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, name);
            statement.setString(2, type);
            statement.setString(3, logoPath);
            statement.setString(4, websiteUrl);
            statement.setInt(5, displayOrder);
            statement.setLong(6, id);
            return statement.executeUpdate();
        }
    }

    public int deleteOrganizer(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "delete from organizers where id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    public void insertMaterial(Connection connection,
                               String title,
                               String description,
                               String fileName,
                               String storedPath,
                               long fileSize,
                               int displayOrder) throws SQLException {
        String sql = "insert into materials (title, description, file_name, stored_path, " +
                "file_size, display_order) values (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            statement.setString(2, description);
            statement.setString(3, fileName);
            statement.setString(4, storedPath);
            statement.setLong(5, fileSize);
            statement.setInt(6, displayOrder);
            statement.executeUpdate();
        }
    }

    public int updateMaterial(Connection connection,
                              long id,
                              String title,
                              String description,
                              String fileName,
                              String storedPath,
                              long fileSize,
                              int displayOrder) throws SQLException {
        String sql = "update materials set title = ?, description = ?, file_name = ?, " +
                "stored_path = ?, file_size = ?, display_order = ? where id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, title);
            statement.setString(2, description);
            statement.setString(3, fileName);
            statement.setString(4, storedPath);
            statement.setLong(5, fileSize);
            statement.setInt(6, displayOrder);
            statement.setLong(7, id);
            return statement.executeUpdate();
        }
    }

    public int deleteMaterial(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "delete from materials where id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    public Optional<Long> findMaterialSize(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "select file_size from materials where id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(resultSet.getLong(1));
            }
        }
    }

    public void insertReport(Connection connection,
                             Long topicId,
                             long expertId,
                             String title,
                             String summary,
                             String reportType,
                             Timestamp startAt,
                             Timestamp endAt,
                             String location,
                             int displayOrder,
                             String pptName,
                             String pptPath) throws SQLException {
        String sql = "insert into reports (topic_id, expert_id, title, summary, report_type, " +
                "start_at, end_at, location, display_order, ppt_name, ppt_path) " +
                "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            setNullableLong(statement, 1, topicId);
            statement.setLong(2, expertId);
            statement.setString(3, title);
            statement.setString(4, summary);
            statement.setString(5, reportType);
            statement.setTimestamp(6, startAt);
            statement.setTimestamp(7, endAt);
            statement.setString(8, location);
            statement.setInt(9, displayOrder);
            statement.setString(10, pptName);
            statement.setString(11, pptPath);
            statement.executeUpdate();
        }
    }

    public int updateReport(Connection connection,
                            long id,
                            Long topicId,
                            long expertId,
                            String title,
                            String summary,
                            String reportType,
                            Timestamp startAt,
                            Timestamp endAt,
                            String location,
                            int displayOrder,
                            String pptName,
                            String pptPath) throws SQLException {
        String sql = "update reports set topic_id = ?, expert_id = ?, title = ?, summary = ?, " +
                "report_type = ?, start_at = ?, end_at = ?, location = ?, display_order = ?, " +
                "ppt_name = ?, ppt_path = ? where id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            setNullableLong(statement, 1, topicId);
            statement.setLong(2, expertId);
            statement.setString(3, title);
            statement.setString(4, summary);
            statement.setString(5, reportType);
            statement.setTimestamp(6, startAt);
            statement.setTimestamp(7, endAt);
            statement.setString(8, location);
            statement.setInt(9, displayOrder);
            statement.setString(10, pptName);
            statement.setString(11, pptPath);
            statement.setLong(12, id);
            return statement.executeUpdate();
        }
    }

    public int deleteReport(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "delete from reports where id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    public void insertExpert(Connection connection,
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
        String sql = "insert into experts (expert_type, name, gender, work_unit, address, " +
                "postal_code, personal_website, bio, photo_path, display_order) " +
                "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, expertType);
            statement.setString(2, name);
            statement.setString(3, gender);
            statement.setString(4, workUnit);
            statement.setString(5, address);
            statement.setString(6, postalCode);
            statement.setString(7, personalWebsite);
            statement.setString(8, bio);
            statement.setString(9, photoPath);
            statement.setInt(10, displayOrder);
            statement.executeUpdate();
        }
    }

    public int updateExpert(Connection connection,
                            long id,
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
        String sql = "update experts set expert_type = ?, name = ?, gender = ?, work_unit = ?, " +
                "address = ?, postal_code = ?, personal_website = ?, bio = ?, photo_path = ?, " +
                "display_order = ? where id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, expertType);
            statement.setString(2, name);
            statement.setString(3, gender);
            statement.setString(4, workUnit);
            statement.setString(5, address);
            statement.setString(6, postalCode);
            statement.setString(7, personalWebsite);
            statement.setString(8, bio);
            statement.setString(9, photoPath);
            statement.setInt(10, displayOrder);
            statement.setLong(11, id);
            return statement.executeUpdate();
        }
    }

    public int deleteExpert(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "delete from experts where id = ?")) {
            statement.setLong(1, id);
            return statement.executeUpdate();
        }
    }

    public long countReportsByExpert(Connection connection, long expertId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "select count(*) from reports where expert_id = ?")) {
            statement.setLong(1, expertId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    private void setNullableLong(PreparedStatement statement, int index, Long value)
            throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.BIGINT);
        } else {
            statement.setLong(index, value);
        }
    }
}
