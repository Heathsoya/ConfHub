package com.confhub.paper.dao;

import com.confhub.paper.model.PaperAuthor;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PaperAuthorDao {

    private static final String SQL_INSERT =
            "insert into paper_authors (paper_id, seq_no, name, name_pinyin, email, " +
            "is_co_first, is_corresponding, corresponding_order) values (?, ?, ?, ?, ?, ?, ?, ?)";
    private static final String SQL_DELETE_BY_PAPER =
            "delete from paper_authors where paper_id = ?";
    private static final String SQL_FIND_BY_PAPER =
            "select id, paper_id, seq_no, name, name_pinyin, email, is_co_first, " +
            "is_corresponding, corresponding_order from paper_authors " +
            "where paper_id = ? order by seq_no";

    public long insert(Connection connection, PaperAuthor author) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, author.getPaperId());
            statement.setInt(2, author.getSeqNo());
            statement.setString(3, author.getName());
            statement.setString(4, author.getNamePinyin());
            statement.setString(5, author.getEmail());
            statement.setBoolean(6, author.isCoFirst());
            statement.setBoolean(7, author.isCorresponding());
            if (author.getCorrespondingOrder() == null) {
                statement.setNull(8, Types.INTEGER);
            } else {
                statement.setInt(8, author.getCorrespondingOrder());
            }
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("创建论文作者后未返回主键");
    }

    public void deleteByPaper(Connection connection, long paperId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_BY_PAPER)) {
            statement.setLong(1, paperId);
            statement.executeUpdate();
        }
    }

    public List<PaperAuthor> findByPaper(Connection connection, long paperId) throws SQLException {
        List<PaperAuthor> authors = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_PAPER)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    PaperAuthor author = new PaperAuthor();
                    author.setId(resultSet.getLong("id"));
                    author.setPaperId(resultSet.getLong("paper_id"));
                    author.setSeqNo(resultSet.getInt("seq_no"));
                    author.setName(resultSet.getString("name"));
                    author.setNamePinyin(resultSet.getString("name_pinyin"));
                    author.setEmail(resultSet.getString("email"));
                    author.setCoFirst(resultSet.getBoolean("is_co_first"));
                    author.setCorresponding(resultSet.getBoolean("is_corresponding"));
                    int order = resultSet.getInt("corresponding_order");
                    author.setCorrespondingOrder(resultSet.wasNull() ? null : order);
                    authors.add(author);
                }
            }
        }
        return authors;
    }
}
