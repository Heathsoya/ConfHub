package com.confhub.paper.dao;

import com.confhub.paper.model.PaperFile;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class PaperFileDao {

    private static final String SQL_FIND_BY_PAPER =
            "select id, paper_id, file_type, original_name, stored_path, mime_type, " +
            "size_bytes, uploaded_at from paper_files where paper_id = ? order by id";
    private static final String SQL_FIND_MAIN =
            "select id, paper_id, file_type, original_name, stored_path, mime_type, " +
            "size_bytes, uploaded_at from paper_files " +
            "where paper_id = ? and file_type = 'MAIN' order by id desc limit 1";
    private static final String SQL_INSERT =
            "insert into paper_files (paper_id, file_type, original_name, stored_path, mime_type, size_bytes) " +
            "values (?, ?, ?, ?, ?, ?)";
    private static final String SQL_FIND_BY_ID =
            "select id, paper_id, file_type, original_name, stored_path, mime_type, " +
            "size_bytes, uploaded_at from paper_files where id = ? and paper_id = ?";
    private static final String SQL_DELETE_BY_ID =
            "delete from paper_files where id = ? and paper_id = ?";
    private static final String SQL_DELETE_MAIN =
            "delete from paper_files where paper_id = ? and file_type = 'MAIN'";

    public List<PaperFile> findByPaper(Connection connection, long paperId) throws SQLException {
        List<PaperFile> files = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_PAPER)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    files.add(map(resultSet));
                }
            }
        }
        return files;
    }

    public Optional<PaperFile> findMainByPaper(Connection connection, long paperId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_MAIN)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(resultSet));
            }
        }
    }

    public long insert(Connection connection, PaperFile file) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, file.getPaperId());
            statement.setString(2, file.getFileType());
            statement.setString(3, file.getOriginalName());
            statement.setString(4, file.getStoredPath());
            statement.setString(5, file.getMimeType());
            statement.setLong(6, file.getSizeBytes());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("上传论文文件后未返回主键");
    }

    public Optional<PaperFile> findByIdAndPaper(Connection connection, long id, long paperId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_ID)) {
            statement.setLong(1, id);
            statement.setLong(2, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                return Optional.of(map(resultSet));
            }
        }
    }

    public int deleteById(Connection connection, long id, long paperId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_BY_ID)) {
            statement.setLong(1, id);
            statement.setLong(2, paperId);
            return statement.executeUpdate();
        }
    }

    public int deleteMainByPaper(Connection connection, long paperId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_MAIN)) {
            statement.setLong(1, paperId);
            return statement.executeUpdate();
        }
    }

    private PaperFile map(ResultSet resultSet) throws SQLException {
        PaperFile file = new PaperFile();
        file.setId(resultSet.getLong("id"));
        file.setPaperId(resultSet.getLong("paper_id"));
        file.setFileType(resultSet.getString("file_type"));
        file.setOriginalName(resultSet.getString("original_name"));
        file.setStoredPath(resultSet.getString("stored_path"));
        file.setMimeType(resultSet.getString("mime_type"));
        file.setSizeBytes(resultSet.getLong("size_bytes"));
        file.setUploadedAt(resultSet.getTimestamp("uploaded_at"));
        return file;
    }
}
