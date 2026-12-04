package com.confhub.paper.dao;

import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

@Repository
public class PaperStatusHistoryDao {

    private static final String SQL_INSERT =
            "insert into paper_status_history (paper_id, from_status, to_status, changed_by, remark) " +
            "values (?, ?, ?, ?, ?)";

    public void insert(Connection connection,
                       long paperId,
                       String fromStatus,
                       String toStatus,
                       long changedBy,
                       String remark) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, paperId);
            statement.setString(2, fromStatus);
            statement.setString(3, toStatus);
            statement.setLong(4, changedBy);
            statement.setString(5, remark);
            statement.executeUpdate();
        }
    }
}
