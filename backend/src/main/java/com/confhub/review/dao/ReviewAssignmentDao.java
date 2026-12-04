package com.confhub.review.dao;

import com.confhub.review.dto.ReviewWorkbenchItem;
import com.confhub.review.model.ReviewAssignment;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class ReviewAssignmentDao {

    private static final String SQL_FIND_BY_ID_AND_REVIEWER =
            "select ra.id, ra.round_id, ra.reviewer_id, ra.assigned_by, ra.assigned_at, " +
            "ra.status, ra.is_auto, rr.paper_id, rr.round_no, rr.status as round_status " +
            "from review_assignments ra " +
            "join review_rounds rr on rr.id = ra.round_id " +
            "where ra.id = ? and ra.reviewer_id = ? and rr.status <> 'DRAFT'";

    private static final String SQL_EXISTS_FOR_REVIEWER =
            "select 1 from review_assignments ra " +
            "join review_rounds rr on rr.id = ra.round_id " +
            "where rr.paper_id = ? and ra.reviewer_id = ? " +
            "and rr.status in ('PUBLISHED', 'COMPLETED') " +
            "and ra.status in ('ASSIGNED', 'SUBMITTED') limit 1";

    private static final String SQL_WORKBENCH =
            "select ra.id as assignment_id, ra.status as assignment_status, ra.assigned_at, " +
            "p.id as paper_id, p.paper_no, p.title_zh, p.title_en, " +
            "pt.name_zh as type_name, p.status as paper_status, " +
            "ps.name_zh as paper_status_name, " +
            "(select string_agg(coalesce(pk.keyword_zh, pk.keyword_en), ', ' order by pk.seq_no) " +
            " from paper_keywords pk where pk.paper_id = p.id) as keywords, " +
            "r.submitted_at as review_submitted_at " +
            "from review_assignments ra " +
            "join review_rounds rr on rr.id = ra.round_id " +
            "join papers p on p.id = rr.paper_id " +
            "join paper_types pt on pt.code = p.type_code " +
            "join paper_statuses ps on ps.code = p.status " +
            "left join reviews r on r.assignment_id = ra.id " +
            "where ra.reviewer_id = ? and rr.status <> 'DRAFT' " +
            "order by ra.assigned_at desc, ra.id desc";

    private static final String SQL_UPDATE_STATUS =
            "update review_assignments set status = ? " +
            "where id = ? and reviewer_id = ? and status = ?";

    private static final String SQL_COUNT_NOT_SUBMITTED =
            "select count(*) from review_assignments " +
            "where round_id = ? and status <> 'SUBMITTED'";

    public Optional<ReviewAssignment> findByIdAndReviewer(Connection connection,
                                                          long assignmentId,
                                                          long reviewerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_ID_AND_REVIEWER)) {
            statement.setLong(1, assignmentId);
            statement.setLong(2, reviewerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                ReviewAssignment assignment = new ReviewAssignment();
                assignment.setId(resultSet.getLong("id"));
                assignment.setRoundId(resultSet.getLong("round_id"));
                assignment.setReviewerId(resultSet.getLong("reviewer_id"));
                long assignedBy = resultSet.getLong("assigned_by");
                assignment.setAssignedBy(resultSet.wasNull() ? null : assignedBy);
                assignment.setAssignedAt(resultSet.getTimestamp("assigned_at"));
                assignment.setStatus(resultSet.getString("status"));
                assignment.setAuto(resultSet.getBoolean("is_auto"));
                assignment.setPaperId(resultSet.getLong("paper_id"));
                assignment.setRoundNo(resultSet.getInt("round_no"));
                assignment.setRoundStatus(resultSet.getString("round_status"));
                return Optional.of(assignment);
            }
        }
    }

    /**
     * 文件/论文详情访问：只认已发布/已完成轮次下的有效分配。
     */
    public boolean existsForReviewer(Connection connection, long paperId, long reviewerId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_EXISTS_FOR_REVIEWER)) {
            statement.setLong(1, paperId);
            statement.setLong(2, reviewerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public List<ReviewWorkbenchItem> findWorkbench(Connection connection, long reviewerId)
            throws SQLException {
        List<ReviewWorkbenchItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_WORKBENCH)) {
            statement.setLong(1, reviewerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    ReviewWorkbenchItem item = new ReviewWorkbenchItem();
                    item.setAssignmentId(resultSet.getLong("assignment_id"));
                    item.setAssignmentStatus(resultSet.getString("assignment_status"));
                    item.setAssignedAt(resultSet.getTimestamp("assigned_at"));
                    item.setPaperId(resultSet.getLong("paper_id"));
                    item.setPaperNo(resultSet.getString("paper_no"));
                    item.setTitleZh(resultSet.getString("title_zh"));
                    item.setTitleEn(resultSet.getString("title_en"));
                    item.setTypeName(resultSet.getString("type_name"));
                    item.setPaperStatus(resultSet.getString("paper_status"));
                    item.setPaperStatusName(resultSet.getString("paper_status_name"));
                    item.setKeywords(resultSet.getString("keywords"));
                    item.setReviewSubmittedAt(resultSet.getTimestamp("review_submitted_at"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    public int updateStatus(Connection connection,
                            long assignmentId,
                            long reviewerId,
                            String fromStatus,
                            String toStatus) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_STATUS)) {
            statement.setString(1, toStatus);
            statement.setLong(2, assignmentId);
            statement.setLong(3, reviewerId);
            statement.setString(4, fromStatus);
            return statement.executeUpdate();
        }
    }

    public int countNotSubmitted(Connection connection, long roundId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COUNT_NOT_SUBMITTED)) {
            statement.setLong(1, roundId);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getInt(1);
            }
        }
    }
}
