package com.confhub.portal.dao;

import com.confhub.portal.dto.ConferenceInfoResponse;
import com.confhub.portal.dto.ContentFileRef;
import com.confhub.portal.dto.ExpertItem;
import com.confhub.portal.dto.ImportantDateItem;
import com.confhub.portal.dto.MaterialItem;
import com.confhub.portal.dto.NoticeItem;
import com.confhub.portal.dto.OrganizerItem;
import com.confhub.portal.dto.RegistrationRequest;
import com.confhub.portal.dto.ReportItem;
import com.confhub.portal.dto.ScheduleItem;
import com.confhub.portal.dto.TopicItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class PublicContentDao {

    private static final String SQL_NOTICE_VALID =
            " where (valid_from is null or valid_from <= current_timestamp) " +
            " and (valid_until is null or valid_until >= current_timestamp)";

    public Optional<ConferenceInfoResponse> findConference(Connection connection) throws SQLException {
        String sql = "select id, name, introduction, cfp_text, venue, contact_email, contact_phone " +
                "from conference_info where id = 1";
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            if (!resultSet.next()) {
                return Optional.empty();
            }
            return Optional.of(new ConferenceInfoResponse(
                    resultSet.getInt("id"),
                    resultSet.getString("name"),
                    resultSet.getString("introduction"),
                    resultSet.getString("cfp_text"),
                    resultSet.getString("venue"),
                    resultSet.getString("contact_email"),
                    resultSet.getString("contact_phone")));
        }
    }

    public List<OrganizerItem> findOrganizers(Connection connection) throws SQLException {
        String sql = "select id, name, organizer_type, logo_path, website_url, display_order " +
                "from organizers order by display_order, id";
        List<OrganizerItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                long id = resultSet.getLong("id");
                items.add(new OrganizerItem(
                        id,
                        resultSet.getString("name"),
                        resultSet.getString("organizer_type"),
                        resultSet.getString("logo_path") == null
                                ? null : "/api/public/organizers/" + id + "/logo",
                        resultSet.getString("website_url"),
                        resultSet.getInt("display_order")));
            }
        }
        return items;
    }

    public List<ImportantDateItem> findImportantDates(Connection connection) throws SQLException {
        String sql = "select id, code, title, start_at, end_at, display_order " +
                "from important_dates order by display_order, id";
        List<ImportantDateItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                items.add(new ImportantDateItem(
                        resultSet.getLong("id"),
                        resultSet.getString("code"),
                        resultSet.getString("title"),
                        resultSet.getTimestamp("start_at"),
                        resultSet.getTimestamp("end_at"),
                        resultSet.getInt("display_order")));
            }
        }
        return items;
    }

    public List<NoticeItem> findNotices(Connection connection, boolean urgentOnly)
            throws SQLException {
        String sql = "select id, title, content, publisher, is_urgent, valid_from, valid_until, " +
                "pdf_path, created_at from notices" + SQL_NOTICE_VALID
                + (urgentOnly ? " and is_urgent = true" : "")
                + " order by is_urgent desc, created_at desc, id desc";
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
                        resultSet.getTimestamp("created_at")));
            }
        }
        return items;
    }

    public List<MaterialItem> findMaterials(Connection connection) throws SQLException {
        String sql = "select id, title, description, file_name, file_size, uploaded_at, display_order " +
                "from materials order by display_order, uploaded_at desc, id desc";
        List<MaterialItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                long id = resultSet.getLong("id");
                items.add(new MaterialItem(
                        id,
                        resultSet.getString("title"),
                        resultSet.getString("description"),
                        resultSet.getString("file_name"),
                        resultSet.getLong("file_size"),
                        resultSet.getTimestamp("uploaded_at"),
                        resultSet.getInt("display_order"),
                        "/api/public/materials/" + id + "/file"));
            }
        }
        return items;
    }

    public List<TopicItem> findTopics(Connection connection) throws SQLException {
        String sql = "select t.id, t.name, t.description, t.display_order, " +
                "(select count(*) from reports r where r.topic_id = t.id) as report_count " +
                "from topics t order by t.display_order, t.id";
        List<TopicItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                items.add(new TopicItem(
                        resultSet.getLong("id"),
                        resultSet.getString("name"),
                        resultSet.getString("description"),
                        resultSet.getLong("report_count"),
                        resultSet.getInt("display_order")));
            }
        }
        return items;
    }

    public List<ExpertItem> findExperts(Connection connection, String type) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "select id, expert_type, name, gender, work_unit, address, postal_code, " +
                "personal_website, bio, photo_path, display_order from experts");
        if (type != null && !type.isBlank()) {
            sql.append(" where expert_type = ?");
        }
        sql.append(" order by case expert_type when 'CHAIR' then 1 " +
                "when 'COMMITTEE' then 2 else 3 end, display_order, id");

        List<ExpertItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            if (type != null && !type.isBlank()) {
                statement.setString(1, type.trim());
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    long id = resultSet.getLong("id");
                    items.add(new ExpertItem(
                            id,
                            resultSet.getString("expert_type"),
                            resultSet.getString("name"),
                            resultSet.getString("gender"),
                            resultSet.getString("work_unit"),
                            resultSet.getString("address"),
                            resultSet.getString("postal_code"),
                            resultSet.getString("personal_website"),
                            resultSet.getString("bio"),
                            resultSet.getString("photo_path") == null
                                    ? null : "/api/public/experts/" + id + "/photo",
                            resultSet.getInt("display_order")));
                }
            }
        }
        return items;
    }

    public List<ReportItem> findReports(Connection connection) throws SQLException {
        String sql = "select r.id, r.title, r.summary, r.report_type, r.topic_id, t.name as topic_name, " +
                "r.expert_id, e.name as expert_name, e.photo_path, r.ppt_path, " +
                "r.start_at, r.end_at, r.location, r.display_order " +
                "from reports r join experts e on e.id = r.expert_id " +
                "left join topics t on t.id = r.topic_id " +
                "order by r.display_order, r.id";
        List<ReportItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                long id = resultSet.getLong("id");
                long expertId = resultSet.getLong("expert_id");
                long topicId = resultSet.getLong("topic_id");
                Long topic = resultSet.wasNull() ? null : topicId;
                items.add(new ReportItem(
                        id,
                        resultSet.getString("title"),
                        resultSet.getString("summary"),
                        resultSet.getString("report_type"),
                        topic,
                        resultSet.getString("topic_name"),
                        expertId,
                        resultSet.getString("expert_name"),
                        resultSet.getString("photo_path") == null
                                ? null : "/api/public/experts/" + expertId + "/photo",
                        resultSet.getTimestamp("start_at"),
                        resultSet.getTimestamp("end_at"),
                        resultSet.getString("location"),
                        resultSet.getString("ppt_path") == null
                                ? null : "/api/public/reports/" + id + "/ppt",
                        resultSet.getInt("display_order")));
            }
        }
        return items;
    }

    public List<ScheduleItem> findSchedule(Connection connection) throws SQLException {
        String sql = "select id, to_char(item_date, 'YYYY-MM-DD') as item_date, " +
                "to_char(start_time, 'HH24:MI') as start_time, " +
                "to_char(end_time, 'HH24:MI') as end_time, title, item_type, location, " +
                "description, display_order from schedule_items " +
                "order by item_date, start_time, display_order, id";
        List<ScheduleItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                items.add(new ScheduleItem(
                        resultSet.getLong("id"),
                        resultSet.getString("item_date"),
                        resultSet.getString("start_time"),
                        resultSet.getString("end_time"),
                        resultSet.getString("title"),
                        resultSet.getString("item_type"),
                        resultSet.getString("location"),
                        resultSet.getString("description"),
                        resultSet.getInt("display_order")));
            }
        }
        return items;
    }

    public Optional<ContentFileRef> findMaterialFile(Connection connection, long id)
            throws SQLException {
        return findFile(connection,
                "select id, file_name, stored_path from materials where id = ?", id);
    }

    public Optional<ContentFileRef> findNoticePdf(Connection connection, long id)
            throws SQLException {
        return findFile(connection,
                "select id, pdf_name as file_name, pdf_path as stored_path from notices " +
                        "where id = ? and pdf_path is not null", id);
    }

    public Optional<ContentFileRef> findReportPpt(Connection connection, long id)
            throws SQLException {
        return findFile(connection,
                "select id, ppt_name as file_name, ppt_path as stored_path from reports " +
                        "where id = ? and ppt_path is not null", id);
    }

    public Optional<ContentFileRef> findExpertPhoto(Connection connection, long id)
            throws SQLException {
        return findFile(connection,
                "select id, photo_path as file_name, photo_path as stored_path from experts " +
                        "where id = ? and photo_path is not null", id);
    }

    public Optional<ContentFileRef> findOrganizerLogo(Connection connection, long id)
            throws SQLException {
        return findFile(connection,
                "select id, logo_path as file_name, logo_path as stored_path from organizers " +
                        "where id = ? and logo_path is not null", id);
    }

    public long insertRegistration(Connection connection,
                                   RegistrationRequest request,
                                   String email,
                                   String attendeeType) throws SQLException {
        String sql = "insert into attendee_registrations " +
                "(name, email, phone, work_unit, postal_code, attendee_type, remark) " +
                "values (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(
                sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, request.name().trim());
            statement.setString(2, email);
            statement.setString(3, trimToNull(request.phone()));
            statement.setString(4, trimToNull(request.workUnit()));
            statement.setString(5, trimToNull(request.postalCode()));
            statement.setString(6, attendeeType);
            statement.setString(7, trimToNull(request.remark()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("报名后未返回主键");
    }

    public Timestamp findRegistrationCreatedAt(Connection connection, long id)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "select created_at from attendee_registrations where id = ?")) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return null;
                }
                return resultSet.getTimestamp(1);
            }
        }
    }

    private Optional<ContentFileRef> findFile(Connection connection, String sql, long id)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(new ContentFileRef(
                        resultSet.getLong("id"),
                        resultSet.getString("file_name"),
                        resultSet.getString("stored_path")));
            }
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
