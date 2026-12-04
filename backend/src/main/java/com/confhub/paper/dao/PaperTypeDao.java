package com.confhub.paper.dao;

import com.confhub.paper.dto.PaperTypeResponse;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

@Repository
public class PaperTypeDao {

    private static final String SQL_FIND_ACTIVE =
            "select code, name_zh, name_en from paper_types where active = true order by display_order, code";
    private static final String SQL_EXISTS_ACTIVE =
            "select 1 from paper_types where code = ? and active = true";

    public List<PaperTypeResponse> findActive(Connection connection) throws SQLException {
        List<PaperTypeResponse> types = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_ACTIVE);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                PaperTypeResponse type = new PaperTypeResponse();
                type.setCode(resultSet.getString("code"));
                type.setNameZh(resultSet.getString("name_zh"));
                type.setNameEn(resultSet.getString("name_en"));
                types.add(type);
            }
        }
        return types;
    }

    public boolean existsActive(Connection connection, String code) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_EXISTS_ACTIVE)) {
            statement.setString(1, code);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }
}
