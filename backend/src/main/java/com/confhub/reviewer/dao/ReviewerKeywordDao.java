package com.confhub.reviewer.dao;

import com.confhub.reviewer.model.ReviewerKeyword;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

@Repository
public class ReviewerKeywordDao {

    private static final String SQL_INSERT =
            "insert into reviewer_keywords (reviewer_id, keyword_zh, keyword_en) values (?, ?, ?)";
    private static final String SQL_DELETE_BY_REVIEWER =
            "delete from reviewer_keywords where reviewer_id = ?";
    private static final String SQL_FIND_BY_REVIEWER =
            "select reviewer_id, keyword_zh, keyword_en from reviewer_keywords where reviewer_id = ? order by id";

    /**
     * 使用 JDBC 批处理插入关键词，减少多次数据库往返。
     * 调用方负责事务和去重。
     */
    public void insertBatch(Connection connection, long reviewerId, List<ReviewerKeyword> keywords)
            throws SQLException {
        if (keywords == null || keywords.isEmpty()) {
            return;
        }

        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            for (ReviewerKeyword keyword : keywords) {
                statement.setLong(1, reviewerId);
                if (keyword.getKeywordZh() == null) {
                    statement.setNull(2, Types.VARCHAR);
                } else {
                    statement.setString(2, keyword.getKeywordZh());
                }
                if (keyword.getKeywordEn() == null) {
                    statement.setNull(3, Types.VARCHAR);
                } else {
                    statement.setString(3, keyword.getKeywordEn());
                }
                statement.addBatch();
            }
            statement.executeBatch();
        }
    }

    public void deleteByReviewer(Connection connection, long reviewerId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_BY_REVIEWER)) {
            statement.setLong(1, reviewerId);
            statement.executeUpdate();
        }
    }

    public List<ReviewerKeyword> findByReviewer(Connection connection, long reviewerId) throws SQLException {
        List<ReviewerKeyword> keywords = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_REVIEWER)) {
            statement.setLong(1, reviewerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    ReviewerKeyword keyword = new ReviewerKeyword();
                    keyword.setReviewerId(resultSet.getLong("reviewer_id"));
                    keyword.setKeywordZh(resultSet.getString("keyword_zh"));
                    keyword.setKeywordEn(resultSet.getString("keyword_en"));
                    keywords.add(keyword);
                }
            }
        }
        return keywords;
    }
}
