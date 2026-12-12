package com.confhub.reviewer.bidding.dao;

import com.confhub.reviewer.bidding.dto.ReviewBiddingItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class ReviewBiddingDao {

    private static final String SQL_LIST =
            "select p.id, p.paper_no, p.title_zh, p.title_en, p.status, " +
            "(select string_agg(coalesce(pk.keyword_zh, pk.keyword_en), ' / ' order by pk.seq_no) " +
            " from paper_keywords pk where pk.paper_id = p.id) as keywords, " +
            "rb.preference, rb.note, " +
            "case when rc.id is not null then true else false end as declared_conflict, " +
            "rc.reason as conflict_reason " +
            "from papers p " +
            "left join review_bids rb on rb.paper_id = p.id and rb.reviewer_id = ? " +
            "left join review_conflicts rc on rc.paper_id = p.id and rc.reviewer_id = ? " +
            "where p.status in ('SUBMITTED', 'REVIEW_RETURNED') " +
            "and p.submitter_id <> ? " +
            "and not exists (select 1 from paper_authors pa where pa.paper_id = p.id " +
            "                and pa.email is not null and lower(pa.email) = lower(?)) " +
            "order by p.submitted_at desc nulls last, p.id desc";

    private static final String SQL_BIDDABLE_PAPER =
            "select p.id, p.paper_no, p.status, p.submitter_id, " +
            "exists (select 1 from paper_authors pa where pa.paper_id = p.id " +
            "        and pa.email is not null and lower(pa.email) = lower(?)) as author_conflict " +
            "from papers p where p.id = ?";

    private static final String SQL_FIND_BID =
            "select preference, note from review_bids where paper_id = ? and reviewer_id = ?";

    private static final String SQL_INSERT_BID =
            "insert into review_bids (paper_id, reviewer_id, preference, note) values (?, ?, ?, ?)";

    private static final String SQL_UPDATE_BID =
            "update review_bids set preference = ?, note = ?, updated_at = current_timestamp " +
            "where paper_id = ? and reviewer_id = ?";

    private static final String SQL_DELETE_BID =
            "delete from review_bids where paper_id = ? and reviewer_id = ?";

    private static final String SQL_FIND_CONFLICT =
            "select reason from review_conflicts where paper_id = ? and reviewer_id = ?";

    private static final String SQL_INSERT_CONFLICT =
            "insert into review_conflicts (paper_id, reviewer_id, reason, declared_by) " +
            "values (?, ?, ?, ?)";

    private static final String SQL_UPDATE_CONFLICT =
            "update review_conflicts set reason = ?, declared_by = ? " +
            "where paper_id = ? and reviewer_id = ?";

    private static final String SQL_DELETE_CONFLICT =
            "delete from review_conflicts where paper_id = ? and reviewer_id = ?";

    public List<ReviewBiddingItem> findEligiblePapers(Connection connection,
                                                      long reviewerId,
                                                      String reviewerEmail) throws SQLException {
        List<ReviewBiddingItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_LIST)) {
            statement.setLong(1, reviewerId);
            statement.setLong(2, reviewerId);
            statement.setLong(3, reviewerId);
            statement.setString(4, reviewerEmail);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(new ReviewBiddingItem(
                            resultSet.getLong("id"),
                            resultSet.getString("paper_no"),
                            resultSet.getString("title_zh"),
                            resultSet.getString("title_en"),
                            resultSet.getString("status"),
                            resultSet.getString("keywords"),
                            resultSet.getString("preference"),
                            resultSet.getString("note"),
                            resultSet.getBoolean("declared_conflict"),
                            resultSet.getString("conflict_reason")));
                }
            }
        }
        return items;
    }

    public Optional<BiddablePaper> findBiddablePaper(Connection connection,
                                                     long paperId,
                                                     String reviewerEmail) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_BIDDABLE_PAPER)) {
            statement.setString(1, reviewerEmail);
            statement.setLong(2, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(new BiddablePaper(
                        resultSet.getLong("id"),
                        resultSet.getString("paper_no"),
                        resultSet.getString("status"),
                        resultSet.getLong("submitter_id"),
                        resultSet.getBoolean("author_conflict")));
            }
        }
    }

    public Optional<BidState> findBid(Connection connection, long paperId, long reviewerId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BID)) {
            statement.setLong(1, paperId);
            statement.setLong(2, reviewerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(new BidState(
                        resultSet.getString("preference"), resultSet.getString("note")));
            }
        }
    }

    public void insertBid(Connection connection, long paperId, long reviewerId,
                          String preference, String note) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT_BID)) {
            statement.setLong(1, paperId);
            statement.setLong(2, reviewerId);
            statement.setString(3, preference);
            statement.setString(4, note);
            statement.executeUpdate();
        }
    }

    public void updateBid(Connection connection, long paperId, long reviewerId,
                          String preference, String note) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_BID)) {
            statement.setString(1, preference);
            statement.setString(2, note);
            statement.setLong(3, paperId);
            statement.setLong(4, reviewerId);
            statement.executeUpdate();
        }
    }

    public void deleteBid(Connection connection, long paperId, long reviewerId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_BID)) {
            statement.setLong(1, paperId);
            statement.setLong(2, reviewerId);
            statement.executeUpdate();
        }
    }

    public Optional<String> findConflictReason(Connection connection,
                                               long paperId,
                                               long reviewerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_CONFLICT)) {
            statement.setLong(1, paperId);
            statement.setLong(2, reviewerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next()
                        ? Optional.of(resultSet.getString("reason"))
                        : Optional.empty();
            }
        }
    }

    public void insertConflict(Connection connection, long paperId, long reviewerId,
                               String reason, long declaredBy) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT_CONFLICT)) {
            statement.setLong(1, paperId);
            statement.setLong(2, reviewerId);
            statement.setString(3, reason);
            statement.setLong(4, declaredBy);
            statement.executeUpdate();
        }
    }

    public void updateConflict(Connection connection, long paperId, long reviewerId,
                               String reason, long declaredBy) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_CONFLICT)) {
            statement.setString(1, reason);
            statement.setLong(2, declaredBy);
            statement.setLong(3, paperId);
            statement.setLong(4, reviewerId);
            statement.executeUpdate();
        }
    }

    public void deleteConflict(Connection connection, long paperId, long reviewerId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_CONFLICT)) {
            statement.setLong(1, paperId);
            statement.setLong(2, reviewerId);
            statement.executeUpdate();
        }
    }

    public record BiddablePaper(long id, String paperNo, String status,
                                long submitterId, boolean authorConflict) {
    }

    public record BidState(String preference, String note) {
    }
}
