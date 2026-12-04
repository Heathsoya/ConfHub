package com.confhub.review.dao;

import com.confhub.review.model.ReviewRound;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

@Repository
public class ReviewRoundDao {

    private static final String SQL_FIND_FOR_UPDATE =
            "select id, paper_id, round_no, status, required_reviewers, " +
            "published_by, published_at, created_at " +
            "from review_rounds where id = ? for update";

    private static final String SQL_FIND_BY_PAPER_AND_ID =
            "select id, paper_id, round_no, status, required_reviewers, " +
            "published_by, published_at, created_at " +
            "from review_rounds where paper_id = ? and id = ?";

    private static final String SQL_FIND_LATEST_BY_PAPER =
            "select id, paper_id, round_no, status, required_reviewers, " +
            "published_by, published_at, created_at " +
            "from review_rounds where paper_id = ? order by round_no desc limit 1";

    private static final String SQL_CREATE_DRAFT =
            "insert into review_rounds (paper_id, round_no, status, required_reviewers) " +
            "values (?, ?, 'DRAFT', ?)";

    private static final String SQL_PUBLISH =
            "update review_rounds set status = 'PUBLISHED', published_by = ?, " +
            "published_at = current_timestamp where id = ? and status = 'DRAFT'";

    private static final String SQL_UPDATE_REQUIRED =
            "update review_rounds set required_reviewers = ? " +
            "where id = ? and status = 'DRAFT'";

    private static final String SQL_COMPLETE =
            "update review_rounds set status = 'COMPLETED' where id = ? and status = 'PUBLISHED'";

    /**
     * 锁定轮次行，串行化同一论文最后几份评审的“是否全部提交”判断。
     */
    public Optional<ReviewRound> findByIdForUpdate(Connection connection, long roundId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_FOR_UPDATE)) {
            statement.setLong(1, roundId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapRound(resultSet));
            }
        }
    }

    public Optional<ReviewRound> findByPaperAndId(Connection connection, long paperId, long roundId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_PAPER_AND_ID)) {
            statement.setLong(1, paperId);
            statement.setLong(2, roundId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapRound(resultSet));
            }
        }
    }

    public Optional<ReviewRound> findLatestByPaper(Connection connection, long paperId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_LATEST_BY_PAPER)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(mapRound(resultSet));
            }
        }
    }

    public long createDraft(Connection connection,
                            long paperId,
                            int roundNo,
                            int requiredReviewers) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                SQL_CREATE_DRAFT, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, paperId);
            statement.setInt(2, roundNo);
            statement.setInt(3, requiredReviewers);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("创建评审轮次后未返回主键");
    }

    public int updateRequiredReviewers(Connection connection, long roundId, int requiredReviewers)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_REQUIRED)) {
            statement.setInt(1, requiredReviewers);
            statement.setLong(2, roundId);
            return statement.executeUpdate();
        }
    }

    public int publish(Connection connection, long roundId, long adminId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_PUBLISH)) {
            statement.setLong(1, adminId);
            statement.setLong(2, roundId);
            return statement.executeUpdate();
        }
    }

    public int complete(Connection connection, long roundId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_COMPLETE)) {
            statement.setLong(1, roundId);
            return statement.executeUpdate();
        }
    }

    private ReviewRound mapRound(ResultSet resultSet) throws SQLException {
        ReviewRound round = new ReviewRound();
        round.setId(resultSet.getLong("id"));
        round.setPaperId(resultSet.getLong("paper_id"));
        round.setRoundNo(resultSet.getInt("round_no"));
        round.setStatus(resultSet.getString("status"));
        round.setRequiredReviewers(resultSet.getInt("required_reviewers"));
        long publishedBy = resultSet.getLong("published_by");
        round.setPublishedBy(resultSet.wasNull() ? null : publishedBy);
        round.setPublishedAt(resultSet.getTimestamp("published_at"));
        round.setCreatedAt(resultSet.getTimestamp("created_at"));
        return round;
    }
}
