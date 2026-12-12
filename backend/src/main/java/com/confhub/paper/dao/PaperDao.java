package com.confhub.paper.dao;

import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.dto.PaperListItemResponse;
import com.confhub.paper.model.Paper;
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
public class PaperDao {

    private static final String SQL_INSERT =
            "insert into papers (paper_no, submitter_id, type_code, title_zh, title_en, " +
            "abstract_zh, abstract_en, status) values (?, ?, ?, ?, ?, ?, ?, 'DRAFT')";
    private static final String SQL_EXISTS_NO =
            "select 1 from papers where paper_no = ?";
    private static final String SQL_FIND_BY_ID_OWNER =
            "select id, paper_no, submitter_id, type_code, title_zh, title_en, " +
            "abstract_zh, abstract_en, status from papers where id = ? and submitter_id = ?";
    private static final String SQL_FIND_BY_ID =
            "select id, paper_no, submitter_id, type_code, title_zh, title_en, " +
            "abstract_zh, abstract_en, status, final_file_name, final_file_path, " +
            "final_submitted_at from papers where id = ?";
    private static final String SQL_UPDATE_DRAFT =
            "update papers set type_code = ?, title_zh = ?, title_en = ?, abstract_zh = ?, abstract_en = ? " +
            "where id = ? and submitter_id = ? and status = 'DRAFT'";
    private static final String SQL_UPDATE_STATUS =
            "update papers set status = ?, submitted_at = CURRENT_TIMESTAMP " +
            "where id = ? and submitter_id = ? and status = 'DRAFT'";
    private static final String SQL_UPDATE_STATUS_FROM =
            "update papers set status = ?, submitted_at = CURRENT_TIMESTAMP " +
            "where id = ? and submitter_id = ? and status = ?";
    private static final String SQL_DELETE_DRAFT =
            "delete from papers where id = ? and submitter_id = ? and status = 'DRAFT'";
    private static final String SQL_LIST_BASE =
            "select p.id, p.paper_no, p.type_code, pt.name_zh as type_name, " +
            "p.title_zh, p.title_en, p.abstract_zh, p.abstract_en, " +
            "p.status, ps.name_zh as status_name, p.submitted_at, " +
            "(select string_agg(pa.name, ', ' order by pa.seq_no) from paper_authors pa " +
            " where pa.paper_id = p.id) as author_names, " +
            "(select count(*) from paper_keywords pk where pk.paper_id = p.id) as keyword_count " +
            "from papers p " +
            "join paper_types pt on pt.code = p.type_code " +
            "join paper_statuses ps on ps.code = p.status";
    private static final String SQL_DETAIL_BASE =
            "select p.id, p.paper_no, p.type_code, pt.name_zh as type_name, " +
            "p.title_zh, p.title_en, p.abstract_zh, p.abstract_en, p.status, " +
            "ps.name_zh as status_name, p.submitted_at, p.final_file_name, p.final_submitted_at " +
            "from papers p " +
            "join paper_types pt on pt.code = p.type_code " +
            "join paper_statuses ps on ps.code = p.status " +
            "where p.id = ? and p.submitter_id = ?";
    private static final String SQL_DETAIL_BASE_BY_ID =
            "select p.id, p.paper_no, p.type_code, pt.name_zh as type_name, " +
            "p.title_zh, p.title_en, p.abstract_zh, p.abstract_en, p.status, " +
            "ps.name_zh as status_name, p.submitted_at, p.final_file_name, p.final_submitted_at " +
            "from papers p " +
            "join paper_types pt on pt.code = p.type_code " +
            "join paper_statuses ps on ps.code = p.status " +
            "where p.id = ?";
    private static final String SQL_UPDATE_STATUS_FOR_REVIEW =
            "update papers set status = ? where id = ? and status = ?";
    private static final String SQL_UPDATE_FINAL =
            "update papers set final_file_name = ?, final_file_path = ?, " +
            "final_submitted_at = current_timestamp, status = 'FINAL_SUBMITTED' " +
            "where id = ? and submitter_id = ? and status = 'ACCEPTED'";

    public long insert(Connection connection, Paper paper) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_INSERT, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, paper.getPaperNo());
            statement.setLong(2, paper.getSubmitterId());
            statement.setString(3, paper.getTypeCode());
            statement.setString(4, paper.getTitleZh());
            statement.setString(5, paper.getTitleEn());
            statement.setString(6, paper.getAbstractZh());
            statement.setString(7, paper.getAbstractEn());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }
        throw new SQLException("创建论文后未返回主键");
    }

    public boolean existsByPaperNo(Connection connection, String paperNo) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_EXISTS_NO)) {
            statement.setString(1, paperNo);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public Optional<Paper> findByIdAndSubmitter(Connection connection, long id, long submitterId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_ID_OWNER)) {
            statement.setLong(1, id);
            statement.setLong(2, submitterId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                Paper paper = new Paper();
                paper.setId(resultSet.getLong("id"));
                paper.setPaperNo(resultSet.getString("paper_no"));
                paper.setSubmitterId(resultSet.getLong("submitter_id"));
                paper.setTypeCode(resultSet.getString("type_code"));
                paper.setTitleZh(resultSet.getString("title_zh"));
                paper.setTitleEn(resultSet.getString("title_en"));
                paper.setAbstractZh(resultSet.getString("abstract_zh"));
                paper.setAbstractEn(resultSet.getString("abstract_en"));
                paper.setStatus(resultSet.getString("status"));
                return Optional.of(paper);
            }
        }
    }

    /**
     * 按主键查询（不限制 submitter），供评审流程校验论文状态。
     */
    public Optional<Paper> findById(Connection connection, long id) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_FIND_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                Paper paper = new Paper();
                paper.setId(resultSet.getLong("id"));
                paper.setPaperNo(resultSet.getString("paper_no"));
                paper.setSubmitterId(resultSet.getLong("submitter_id"));
                paper.setTypeCode(resultSet.getString("type_code"));
                paper.setTitleZh(resultSet.getString("title_zh"));
                paper.setTitleEn(resultSet.getString("title_en"));
                paper.setAbstractZh(resultSet.getString("abstract_zh"));
                paper.setAbstractEn(resultSet.getString("abstract_en"));
                paper.setStatus(resultSet.getString("status"));
                paper.setFinalFileName(resultSet.getString("final_file_name"));
                paper.setFinalFilePath(resultSet.getString("final_file_path"));
                paper.setFinalSubmittedAt(resultSet.getTimestamp("final_submitted_at"));
                return Optional.of(paper);
            }
        }
    }

    public int updateDraft(Connection connection, Paper paper, long submitterId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_DRAFT)) {
            statement.setString(1, paper.getTypeCode());
            statement.setString(2, paper.getTitleZh());
            statement.setString(3, paper.getTitleEn());
            statement.setString(4, paper.getAbstractZh());
            statement.setString(5, paper.getAbstractEn());
            statement.setLong(6, paper.getId());
            statement.setLong(7, submitterId);
            return statement.executeUpdate();
        }
    }

    public java.util.List<Long> findIdsByStatus(Connection connection, String status)
            throws SQLException {
        java.util.List<Long> ids = new java.util.ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(
                "select id from papers where status = ? order by id")) {
            statement.setString(1, status);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    ids.add(resultSet.getLong(1));
                }
            }
        }
        return ids;
    }

    public int updateStatus(Connection connection, long id, long submitterId, String status) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_STATUS)) {
            statement.setString(1, status);
            statement.setLong(2, id);
            statement.setLong(3, submitterId);
            return statement.executeUpdate();
        }
    }

    /**
     * 作者提交：允许从 DRAFT 或 REVISION_REQUESTED 进入 SUBMITTED；
     * fromStatus 参与 WHERE，防止并发重复提交。
     */
    public int updateStatusFrom(Connection connection,
                                long id,
                                long submitterId,
                                String fromStatus,
                                String toStatus) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_STATUS_FROM)) {
            statement.setString(1, toStatus);
            statement.setLong(2, id);
            statement.setLong(3, submitterId);
            statement.setString(4, fromStatus);
            return statement.executeUpdate();
        }
    }

    /**
     * 评审流程使用：不带 submitter 条件，用 fromStatus 做乐观并发控制。
     */
    public int updateStatusForReview(Connection connection,
                                     long id,
                                     String fromStatus,
                                     String toStatus) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_STATUS_FOR_REVIEW)) {
            statement.setString(1, toStatus);
            statement.setLong(2, id);
            statement.setString(3, fromStatus);
            return statement.executeUpdate();
        }
    }

    public int updateFinalFile(Connection connection,
                               long paperId,
                               long submitterId,
                               String fileName,
                               String filePath) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_FINAL)) {
            statement.setString(1, fileName);
            statement.setString(2, filePath);
            statement.setLong(3, paperId);
            statement.setLong(4, submitterId);
            return statement.executeUpdate();
        }
    }

    public int deleteDraft(Connection connection, long id, long submitterId) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DELETE_DRAFT)) {
            statement.setLong(1, id);
            statement.setLong(2, submitterId);
            return statement.executeUpdate();
        }
    }

    public List<PaperListItemResponse> findBySubmitter(Connection connection,
                                                       long submitterId,
                                                       String query,
                                                       String status) throws SQLException {
        StringBuilder sql = new StringBuilder(SQL_LIST_BASE);
        List<Object> parameters = new ArrayList<>();
        sql.append(" where p.submitter_id = ?");
        parameters.add(submitterId);

        if (status != null && !status.isBlank()) {
            sql.append(" and p.status = ?");
            parameters.add(status.trim());
        }

        if (query != null && !query.isBlank()) {
            String keyword = query.trim();
            if (containsChinese(keyword)) {
                String like = "%" + keyword + "%";
                sql.append(" and (p.title_zh ILIKE ? or p.abstract_zh ILIKE ? or p.paper_no ILIKE ? " +
                        "or exists (select 1 from paper_keywords pk2 where pk2.paper_id = p.id " +
                        "and (pk2.keyword_zh ILIKE ? or pk2.keyword_en ILIKE ?)))");
                parameters.add(like);
                parameters.add(like);
                parameters.add(like);
                parameters.add(like);
                parameters.add(like);
            } else {
                sql.append(" and to_tsvector('simple', coalesce(p.title_en, '') || ' ' || " +
                        "coalesce(p.abstract_en, '')) @@ plainto_tsquery('simple', ?)");
                parameters.add(keyword);
            }
        }

        sql.append(" order by p.updated_at desc, p.id desc");

        List<PaperListItemResponse> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int index = 0; index < parameters.size(); index++) {
                statement.setObject(index + 1, parameters.get(index));
            }
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(mapListItem(resultSet));
                }
            }
        }
        return items;
    }

    private PaperListItemResponse mapListItem(ResultSet resultSet) throws SQLException {
        PaperListItemResponse item = new PaperListItemResponse();
        item.setId(resultSet.getLong("id"));
        item.setPaperNo(resultSet.getString("paper_no"));
        item.setTypeCode(resultSet.getString("type_code"));
        item.setTypeName(resultSet.getString("type_name"));
        item.setTitleZh(resultSet.getString("title_zh"));
        item.setTitleEn(resultSet.getString("title_en"));
        item.setAbstractZh(resultSet.getString("abstract_zh"));
        item.setAbstractEn(resultSet.getString("abstract_en"));
        item.setStatus(resultSet.getString("status"));
        item.setStatusName(resultSet.getString("status_name"));
        item.setSubmittedAt(resultSet.getTimestamp("submitted_at"));
        item.setAuthorNames(resultSet.getString("author_names"));
        item.setKeywordCount(resultSet.getLong("keyword_count"));
        return item;
    }

    private boolean containsChinese(String value) {
        for (int index = 0; index < value.length(); index++) {
            if (Character.UnicodeScript.of(value.charAt(index)) == Character.UnicodeScript.HAN) {
                return true;
            }
        }
        return false;
    }

    public Optional<PaperDetailResponse> findDetailBase(Connection connection, long id, long submitterId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DETAIL_BASE)) {
            statement.setLong(1, id);
            statement.setLong(2, submitterId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                PaperDetailResponse detail = new PaperDetailResponse();
                detail.setId(resultSet.getLong("id"));
                detail.setPaperNo(resultSet.getString("paper_no"));
                detail.setTypeCode(resultSet.getString("type_code"));
                detail.setTypeName(resultSet.getString("type_name"));
                detail.setTitleZh(resultSet.getString("title_zh"));
                detail.setTitleEn(resultSet.getString("title_en"));
                detail.setAbstractZh(resultSet.getString("abstract_zh"));
                detail.setAbstractEn(resultSet.getString("abstract_en"));
                detail.setStatus(resultSet.getString("status"));
                detail.setStatusName(resultSet.getString("status_name"));
                detail.setSubmittedAt(resultSet.getTimestamp("submitted_at"));
                detail.setFinalFileName(resultSet.getString("final_file_name"));
                detail.setFinalSubmittedAt(resultSet.getTimestamp("final_submitted_at"));
                return Optional.of(detail);
            }
        }
    }

    /**
     * 评审专家详情：不按 submitter 过滤，由 Service 先做分配权限校验。
     */
    public Optional<PaperDetailResponse> findDetailBaseById(Connection connection, long id)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_DETAIL_BASE_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                PaperDetailResponse detail = new PaperDetailResponse();
                detail.setId(resultSet.getLong("id"));
                detail.setPaperNo(resultSet.getString("paper_no"));
                detail.setTypeCode(resultSet.getString("type_code"));
                detail.setTypeName(resultSet.getString("type_name"));
                detail.setTitleZh(resultSet.getString("title_zh"));
                detail.setTitleEn(resultSet.getString("title_en"));
                detail.setAbstractZh(resultSet.getString("abstract_zh"));
                detail.setAbstractEn(resultSet.getString("abstract_en"));
                detail.setStatus(resultSet.getString("status"));
                detail.setStatusName(resultSet.getString("status_name"));
                detail.setSubmittedAt(resultSet.getTimestamp("submitted_at"));
                detail.setFinalFileName(resultSet.getString("final_file_name"));
                detail.setFinalSubmittedAt(resultSet.getTimestamp("final_submitted_at"));
                return Optional.of(detail);
            }
        }
    }
}
