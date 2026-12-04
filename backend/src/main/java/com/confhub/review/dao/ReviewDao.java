package com.confhub.review.dao;

import com.confhub.review.model.Review;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;

@Repository
public class ReviewDao {

    private static final String SQL_INSERT =
            "insert into reviews (assignment_id, topic_conformity, topic_coverage, innovation, " +
            "integrality, literary_presentation, technical_depth, presentation_english, " +
            "overall_organization, recommendation, comments, detail_quality, " +
            "detail_major_rewrite, detail_wrong_topic, detailed_comments) " +
            "values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SQL_FIND_BY_ASSIGNMENT =
            "select id, assignment_id, topic_conformity, topic_coverage, innovation, " +
            "integrality, literary_presentation, technical_depth, presentation_english, " +
            "overall_organization, recommendation, comments, detail_quality, " +
            "detail_major_rewrite, detail_wrong_topic, detailed_comments, " +
            "submitted_at, updated_at from reviews where assignment_id = ?";

    public long insert(Connection connection, Review review) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, review.getAssignmentId());
            statement.setString(2, review.getTopicConformity());
            statement.setString(3, review.getTopicCoverage());
            statement.setString(4, review.getInnovation());
            statement.setString(5, review.getIntegrality());
            statement.setString(6, review.getLiteraryPresentation());
            statement.setString(7, review.getTechnicalDepth());
            statement.setString(8, review.getPresentationEnglish());
            statement.setString(9, review.getOverallOrganization());
            statement.setString(10, review.getRecommendation());
            statement.setString(11, review.getComments());
            statement.setBoolean(12, review.isDetailQuality());
            statement.setBoolean(13, review.isDetailMajorRewrite());
            statement.setBoolean(14, review.isDetailWrongTopic());
            statement.setString(15, review.getDetailedComments());
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("提交评审后未返回主键");
    }

    public Optional<Review> findByAssignment(Connection connection, long assignmentId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_ASSIGNMENT)) {
            statement.setLong(1, assignmentId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(resultSet));
            }
        }
    }

    private Review map(ResultSet resultSet) throws SQLException {
        Review review = new Review();
        review.setId(resultSet.getLong("id"));
        review.setAssignmentId(resultSet.getLong("assignment_id"));
        review.setTopicConformity(resultSet.getString("topic_conformity"));
        review.setTopicCoverage(resultSet.getString("topic_coverage"));
        review.setInnovation(resultSet.getString("innovation"));
        review.setIntegrality(resultSet.getString("integrality"));
        review.setLiteraryPresentation(resultSet.getString("literary_presentation"));
        review.setTechnicalDepth(resultSet.getString("technical_depth"));
        review.setPresentationEnglish(resultSet.getString("presentation_english"));
        review.setOverallOrganization(resultSet.getString("overall_organization"));
        review.setRecommendation(resultSet.getString("recommendation"));
        review.setComments(resultSet.getString("comments"));
        review.setDetailQuality(resultSet.getBoolean("detail_quality"));
        review.setDetailMajorRewrite(resultSet.getBoolean("detail_major_rewrite"));
        review.setDetailWrongTopic(resultSet.getBoolean("detail_wrong_topic"));
        review.setDetailedComments(resultSet.getString("detailed_comments"));
        review.setSubmittedAt(resultSet.getTimestamp("submitted_at"));
        review.setUpdatedAt(resultSet.getTimestamp("updated_at"));
        return review;
    }
}
