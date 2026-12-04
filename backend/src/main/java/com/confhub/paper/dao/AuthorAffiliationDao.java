package com.confhub.paper.dao;

import com.confhub.paper.model.AuthorAffiliation;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class AuthorAffiliationDao {

    private static final String SQL_INSERT =
            "insert into author_affiliations (paper_author_id, seq_no, affiliation_name, postal_code) " +
            "values (?, ?, ?, ?)";
    private static final String SQL_FIND_BY_PAPER =
            "select af.id, af.paper_author_id, af.seq_no, af.affiliation_name, af.postal_code " +
            "from author_affiliations af " +
            "join paper_authors pa on pa.id = af.paper_author_id " +
            "where pa.paper_id = ? order by pa.seq_no, af.seq_no";

    public void insert(Connection connection, AuthorAffiliation affiliation) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT)) {
            statement.setLong(1, affiliation.getPaperAuthorId());
            statement.setInt(2, affiliation.getSeqNo());
            statement.setString(3, affiliation.getAffiliationName());
            statement.setString(4, affiliation.getPostalCode());
            statement.executeUpdate();
        }
    }

    public List<AuthorAffiliation> findByPaper(Connection connection, long paperId) throws SQLException {
        List<AuthorAffiliation> affiliations = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_PAPER)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    AuthorAffiliation affiliation = new AuthorAffiliation();
                    affiliation.setId(resultSet.getLong("id"));
                    affiliation.setPaperAuthorId(resultSet.getLong("paper_author_id"));
                    affiliation.setSeqNo(resultSet.getInt("seq_no"));
                    affiliation.setAffiliationName(resultSet.getString("affiliation_name"));
                    affiliation.setPostalCode(resultSet.getString("postal_code"));
                    affiliations.add(affiliation);
                }
            }
        }
        return affiliations;
    }
}
