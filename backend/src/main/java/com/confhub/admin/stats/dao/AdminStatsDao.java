package com.confhub.admin.stats.dao;

import com.confhub.admin.stats.dto.AdminDecisionStats;
import com.confhub.admin.stats.dto.AdminReviewerLoadItem;
import com.confhub.admin.stats.dto.AdminTrendItem;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AdminStatsDao {

    private static final String SQL_TREND =
            "select month, paper_count from v_submission_trend order by month";

    private static final String SQL_DECISIONS =
            "select decided_count, accepted_count, rejected_count, acceptance_rate " +
            "from v_decision_stats";

    private static final String SQL_REVIEWER_LOAD =
            "select r.reviewer_id, coalesce(up.real_name, u.email) as reviewer_name, " +
            "u.email, r.pending_count, r.completed_count, r.total_count, r.load_rank " +
            "from v_reviewer_load_rank r " +
            "join users u on u.id = r.reviewer_id " +
            "left join user_profiles up on up.user_id = r.reviewer_id " +
            "order by r.load_rank, r.reviewer_id";

    public List<AdminTrendItem> findTrend(Connection connection) throws SQLException {
        List<AdminTrendItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_TREND);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                items.add(new AdminTrendItem(
                        resultSet.getString("month"),
                        resultSet.getLong("paper_count")));
            }
        }
        return items;
    }

    public AdminDecisionStats findDecisionStats(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DECISIONS);
             ResultSet resultSet = statement.executeQuery()) {
            AdminDecisionStats stats = new AdminDecisionStats();
            if (resultSet.next()) {
                stats.setDecidedCount(resultSet.getLong("decided_count"));
                stats.setAcceptedCount(resultSet.getLong("accepted_count"));
                stats.setRejectedCount(resultSet.getLong("rejected_count"));
                stats.setAcceptanceRate(resultSet.getDouble("acceptance_rate"));
            }
            return stats;
        }
    }

    public List<AdminReviewerLoadItem> findReviewerLoad(Connection connection)
            throws SQLException {
        List<AdminReviewerLoadItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_REVIEWER_LOAD);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                AdminReviewerLoadItem item = new AdminReviewerLoadItem();
                item.setReviewerId(resultSet.getLong("reviewer_id"));
                item.setReviewerName(resultSet.getString("reviewer_name"));
                item.setEmail(resultSet.getString("email"));
                item.setPendingCount(resultSet.getLong("pending_count"));
                item.setCompletedCount(resultSet.getLong("completed_count"));
                item.setTotalCount(resultSet.getLong("total_count"));
                item.setLoadRank(resultSet.getLong("load_rank"));
                items.add(item);
            }
        }
        return items;
    }
}
