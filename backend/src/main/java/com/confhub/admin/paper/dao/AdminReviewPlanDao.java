package com.confhub.admin.paper.dao;

import com.confhub.admin.paper.dto.AdminAssignmentItem;
import com.confhub.admin.paper.dto.AdminCandidateItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 管理员评审方案：分配列表、候选评分事实、负载、增删、提醒。
 */
@Repository
public class AdminReviewPlanDao {

    private static final String SQL_ASSIGNMENTS =
            "select ra.id as assignment_id, coalesce(up.real_name, u.email) as reviewer_name, " +
            "u.email as reviewer_email, ra.status, ra.assigned_at, ra.is_auto, rr.round_no " +
            "from review_assignments ra " +
            "join review_rounds rr on rr.id = ra.round_id " +
            "join users u on u.id = ra.reviewer_id " +
            "left join user_profiles up on up.user_id = ra.reviewer_id " +
            "where ra.round_id = ? order by ra.assigned_at, ra.id";

    private static final String SQL_CANDIDATES =
            "select c.reviewer_id, c.reviewer_name, c.email, c.reviewer_work_unit, c.max_papers, " +
            "c.keyword_matches, c.author_email_conflict, c.submitter_email_conflict, " +
            "c.same_unit_hint, c.bid_preference, c.declared_conflict, " +
            "coalesce(l.load_count, 0) as current_load " +
            "from v_paper_reviewer_candidates c " +
            "left join (select reviewer_id, count(*) as load_count " +
            "           from review_assignments " +
            "           where status in ('ASSIGNED', 'SUBMITTED') " +
            "           group by reviewer_id) l on l.reviewer_id = c.reviewer_id " +
            "where c.paper_id = ?";

    private static final String SQL_CANDIDATE_BY_ID = SQL_CANDIDATES + " and c.reviewer_id = ?";

    private static final String SQL_ASSIGNED_IDS =
            "select reviewer_id from review_assignments where round_id = ?";

    private static final String SQL_COUNT_ASSIGNMENTS =
            "select count(*) from review_assignments where round_id = ?";

    private static final String SQL_INSERT_ASSIGNMENT =
            "insert into review_assignments " +
            "(round_id, reviewer_id, assigned_by, status, is_auto) " +
            "values (?, ?, ?, 'ASSIGNED', ?)";

    private static final String SQL_DELETE_ASSIGNMENT =
            "delete from review_assignments where id = ? and round_id = ?";

    private static final String SQL_HAS_UNREAD_ALERT =
            "select 1 from admin_alerts " +
            "where related_paper_id = ? and alert_type = ? and is_read = false limit 1";

    private static final String SQL_INSERT_ALERT =
            "insert into admin_alerts (alert_type, title, content, related_paper_id) " +
            "values (?, ?, ?, ?)";

    public List<AdminAssignmentItem> findAssignments(Connection connection, long roundId)
            throws SQLException {
        List<AdminAssignmentItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_ASSIGNMENTS)) {
            statement.setLong(1, roundId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    AdminAssignmentItem item = new AdminAssignmentItem();
                    item.setAssignmentId(resultSet.getLong("assignment_id"));
                    item.setReviewerName(resultSet.getString("reviewer_name"));
                    item.setReviewerEmail(resultSet.getString("reviewer_email"));
                    item.setStatus(resultSet.getString("status"));
                    item.setAssignedAt(resultSet.getTimestamp("assigned_at"));
                    item.setAuto(resultSet.getBoolean("is_auto"));
                    item.setRoundNo(resultSet.getInt("round_no"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    public List<AdminCandidateItem> findCandidates(Connection connection, long paperId)
            throws SQLException {
        List<AdminCandidateItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_CANDIDATES)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(mapCandidate(resultSet));
                }
            }
        }
        return items;
    }

    public Optional<AdminCandidateItem> findCandidate(Connection connection,
                                                     long paperId,
                                                     long reviewerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_CANDIDATE_BY_ID)) {
            statement.setLong(1, paperId);
            statement.setLong(2, reviewerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapCandidate(resultSet));
            }
        }
    }

    public Set<Long> findAssignedReviewers(Connection connection, long roundId)
            throws SQLException {
        Set<Long> ids = new HashSet<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_ASSIGNED_IDS)) {
            statement.setLong(1, roundId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    ids.add(resultSet.getLong("reviewer_id"));
                }
            }
        }
        return ids;
    }

    public int countAssignments(Connection connection, long roundId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COUNT_ASSIGNMENTS)) {
            statement.setLong(1, roundId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }

    public long insertAssignment(Connection connection,
                                 long roundId,
                                 long reviewerId,
                                 long adminId,
                                 boolean auto) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                SQL_INSERT_ASSIGNMENT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, roundId);
            statement.setLong(2, reviewerId);
            statement.setLong(3, adminId);
            statement.setBoolean(4, auto);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("新增评审分配后未返回主键");
    }

    public int deleteAssignment(Connection connection, long roundId, long assignmentId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_ASSIGNMENT)) {
            statement.setLong(1, assignmentId);
            statement.setLong(2, roundId);
            return statement.executeUpdate();
        }
    }

    public boolean hasUnreadAlert(Connection connection, long paperId, String alertType)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_HAS_UNREAD_ALERT)) {
            statement.setLong(1, paperId);
            statement.setString(2, alertType);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public void insertAlert(Connection connection,
                            long paperId,
                            String alertType,
                            String title,
                            String content) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT_ALERT)) {
            statement.setString(1, alertType);
            statement.setString(2, title);
            statement.setString(3, content);
            statement.setLong(4, paperId);
            statement.executeUpdate();
        }
    }

    private AdminCandidateItem mapCandidate(ResultSet resultSet) throws SQLException {
        AdminCandidateItem item = new AdminCandidateItem();
        item.setReviewerId(resultSet.getLong("reviewer_id"));
        item.setReviewerName(resultSet.getString("reviewer_name"));
        item.setEmail(resultSet.getString("email"));
        item.setWorkUnit(resultSet.getString("reviewer_work_unit"));
        item.setMaxPapers(resultSet.getInt("max_papers"));
        item.setKeywordMatches(resultSet.getInt("keyword_matches"));
        item.setAuthorEmailConflict(resultSet.getBoolean("author_email_conflict"));
        item.setSubmitterEmailConflict(resultSet.getBoolean("submitter_email_conflict"));
        item.setSameUnitHint(resultSet.getBoolean("same_unit_hint"));
        item.setBidPreference(resultSet.getString("bid_preference"));
        item.setDeclaredConflict(resultSet.getBoolean("declared_conflict"));
        item.setCurrentLoad(resultSet.getInt("current_load"));
        return item;
    }
}
