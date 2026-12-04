package com.confhub.paper.dao;

import com.confhub.paper.model.PaperKeyword;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PaperKeywordDao {

    private static final String SQL_INSERT =
            "insert into paper_keywords (paper_id, seq_no, keyword_zh, keyword_en) values (?, ?, ?, ?)";
    private static final String SQL_DELETE_BY_PAPER =
            "delete from paper_keywords where paper_id = ?";
    private static final String SQL_FIND_BY_PAPER =
            "select id, paper_id, seq_no, keyword_zh, keyword_en from paper_keywords " +
            "where paper_id = ? order by seq_no";

    public void insert(Connection connection, PaperKeyword keyword) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, keyword.getPaperId());
            statement.setInt(2, keyword.getSeqNo());
            statement.setString(3, keyword.getKeywordZh());
            statement.setString(4, keyword.getKeywordEn());
            statement.executeUpdate();
        }
    }

    public void deleteByPaper(Connection connection, long paperId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_BY_PAPER)) {
            statement.setLong(1, paperId);
            statement.executeUpdate();
        }
    }

    public List<PaperKeyword> findByPaper(Connection connection, long paperId) throws SQLException {
        List<PaperKeyword> keywords = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_PAPER)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    PaperKeyword keyword = new PaperKeyword();
                    keyword.setId(resultSet.getLong("id"));
                    keyword.setPaperId(resultSet.getLong("paper_id"));
                    keyword.setSeqNo(resultSet.getInt("seq_no"));
                    keyword.setKeywordZh(resultSet.getString("keyword_zh"));
                    keyword.setKeywordEn(resultSet.getString("keyword_en"));
                    keywords.add(keyword);
                }
            }
        }
        return keywords;
    }
}
