package com.confhub.admin.paper.dao;

import com.confhub.admin.paper.dto.AdminAssignmentItem;
import com.confhub.admin.paper.dto.AdminPaperListItem;
import com.confhub.admin.paper.dto.AdminPaperMeta;
import com.confhub.admin.paper.dto.AdminReviewItem;
import com.confhub.admin.paper.dto.AdminRoundInfo;
import com.confhub.review.dto.ReviewResponse;
import com.confhub.review.model.Review;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 管理员论文管理与详情查询。
 * 所有值都通过 PreparedStatement 参数绑定；动态 SQL 只拼固定条件片段。
 */
@Repository
public class AdminPaperDao {

    private static final String SQL_LIST_BASE =
            "select p.id, p.paper_no, p.type_code, pt.name_zh as type_name, p.title_zh, p.title_en, " +
            "u.email as submitter_email, coalesce(up.real_name, '') as submitter_name, " +
            "(select string_agg(pa.name, ', ' order by pa.seq_no) from paper_authors pa " +
            " where pa.paper_id = p.id) as author_names, " +
            "(select count(*) from paper_keywords pk where pk.paper_id = p.id) as keyword_count, " +
            "p.status, ps.name_zh as status_name, p.submitted_at, p.decision, " +
            "coalesce(vs.review_count, 0) as review_count, " +
            "coalesce(vs.accept_votes, 0) as accept_votes, " +
            "coalesce(vs.reject_votes, 0) as reject_votes " +
            "from papers p " +
            "join paper_types pt on pt.code = p.type_code " +
            "join paper_statuses ps on ps.code = p.status " +
            "join users u on u.id = p.submitter_id " +
            "left join user_profiles up on up.user_id = p.submitter_id " +
            "left join v_paper_review_summary vs on vs.paper_id = p.id";

    private static final String SQL_COUNT_BASE = "select count(*) from papers p";

    private static final String SQL_META =
            "select u.email as submitter_email, coalesce(up.real_name, '') as submitter_name, " +
            "p.decision, p.decision_comment, p.decided_at, " +
            "p.final_file_name, p.final_submitted_at " +
            "from papers p " +
            "join users u on u.id = p.submitter_id " +
            "left join user_profiles up on up.user_id = p.submitter_id " +
            "where p.id = ?";

    private static final String SQL_LATEST_ROUND =
            "select id, round_no, status, required_reviewers, published_at " +
            "from review_rounds where paper_id = ? order by round_no desc limit 1";

    private static final String SQL_ASSIGNMENTS =
            "select ra.id as assignment_id, coalesce(up.real_name, u.email) as reviewer_name, " +
            "u.email as reviewer_email, ra.status, ra.assigned_at, ra.is_auto, rr.round_no " +
            "from review_assignments ra " +
            "join review_rounds rr on rr.id = ra.round_id " +
            "join users u on u.id = ra.reviewer_id " +
            "left join user_profiles up on up.user_id = ra.reviewer_id " +
            "where rr.paper_id = ? order by rr.round_no desc, ra.assigned_at";

    private static final String SQL_REVIEWS =
            "select ra.id as assignment_id, coalesce(up.real_name, u.email) as reviewer_name, " +
            "u.email as reviewer_email, r.id, r.topic_conformity, r.topic_coverage, r.innovation, " +
            "r.integrality, r.literary_presentation, r.technical_depth, r.presentation_english, " +
            "r.overall_organization, r.recommendation, r.comments, r.detail_quality, " +
            "r.detail_major_rewrite, r.detail_wrong_topic, r.detailed_comments, " +
            "r.submitted_at, r.updated_at " +
            "from reviews r " +
            "join review_assignments ra on ra.id = r.assignment_id " +
            "join review_rounds rr on rr.id = ra.round_id " +
            "join users u on u.id = ra.reviewer_id " +
            "left join user_profiles up on up.user_id = ra.reviewer_id " +
            "where rr.paper_id = ? order by r.submitted_at, ra.id";

    private static final String SQL_UPDATE_DECISION =
            "update papers set decision = ?, decision_comment = ?, decided_by = ?, " +
            "decided_at = current_timestamp, status = ? " +
            "where id = ? and status = ?";

    public List<AdminPaperListItem> findPage(Connection connection,
                                             String query,
                                             String status,
                                             String type,
                                             int limit,
                                             int offset) throws SQLException {
        StringBuilder sql = new StringBuilder(SQL_LIST_BASE);
        List<Object> parameters = new ArrayList<>();
        appendFilters(sql, parameters, query, status, type);
        sql.append(" order by p.updated_at desc, p.id desc limit ? offset ?");
        parameters.add(limit);
        parameters.add(offset);

        List<AdminPaperListItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    items.add(mapListItem(resultSet));
                }
            }
        }
        return items;
    }

    public long count(Connection connection, String query, String status, String type)
            throws SQLException {
        StringBuilder sql = new StringBuilder(SQL_COUNT_BASE);
        List<Object> parameters = new ArrayList<>();
        appendFilters(sql, parameters, query, status, type);

        try (PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            bind(statement, parameters);
            try (ResultSet resultSet = statement.executeQuery()) {
                resultSet.next();
                return resultSet.getLong(1);
            }
        }
    }

    public Optional<AdminPaperMeta> findMeta(Connection connection, long paperId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_META)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                AdminPaperMeta meta = new AdminPaperMeta();
                meta.setSubmitterEmail(resultSet.getString("submitter_email"));
                meta.setSubmitterName(resultSet.getString("submitter_name"));
                meta.setDecision(resultSet.getString("decision"));
                meta.setDecisionComment(resultSet.getString("decision_comment"));
                meta.setDecidedAt(resultSet.getTimestamp("decided_at"));
                meta.setFinalFileName(resultSet.getString("final_file_name"));
                meta.setFinalSubmittedAt(resultSet.getTimestamp("final_submitted_at"));
                return Optional.of(meta);
            }
        }
    }

    public Optional<AdminRoundInfo> findLatestRound(Connection connection, long paperId)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_LATEST_ROUND)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return Optional.empty();
                }
                AdminRoundInfo round = new AdminRoundInfo();
                round.setRoundId(resultSet.getLong("id"));
                round.setRoundNo(resultSet.getInt("round_no"));
                round.setStatus(resultSet.getString("status"));
                round.setRequiredReviewers(resultSet.getInt("required_reviewers"));
                round.setPublishedAt(resultSet.getTimestamp("published_at"));
                return Optional.of(round);
            }
        }
    }

    public List<AdminAssignmentItem> findAssignments(Connection connection, long paperId)
            throws SQLException {
        List<AdminAssignmentItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_ASSIGNMENTS)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    AdminAssignmentItem item = new AdminAssignmentItem();
                    item.setAssignmentId(resultSet.getLong("assignment_id"));
                    item.setReviewerName(resultSet.getString("reviewer_name"));
                    item.setReviewerEmail(resultSet.getString("reviewer_email"));
                    item.setStatus(resultSet.getString("status"));
                    item.setAssignedAt(resultSet.getTimestamp("assigned_at"));
                    item.setAuto(resultSet.getBoolean("is_auto"));
                    item.setRoundNo(resultSet.getInt("round_no"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    public List<AdminReviewItem> findReviews(Connection connection, long paperId)
            throws SQLException {
        List<AdminReviewItem> items = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement(SQL_REVIEWS)) {
            statement.setLong(1, paperId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    AdminReviewItem item = new AdminReviewItem();
                    item.setAssignmentId(resultSet.getLong("assignment_id"));
                    item.setReviewerName(resultSet.getString("reviewer_name"));
                    item.setReviewerEmail(resultSet.getString("reviewer_email"));
                    item.setReview(ReviewResponse.from(mapReview(resultSet)));
                    items.add(item);
                }
            }
        }
        return items;
    }

    public int updateDecision(Connection connection,
                              long paperId,
                              String decision,
                              String comment,
                              long adminId,
                              String fromStatus) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(SQL_UPDATE_DECISION)) {
            statement.setString(1, decision);
            statement.setString(2, comment);
            statement.setLong(3, adminId);
            statement.setString(4, decision);
            statement.setLong(5, paperId);
            statement.setString(6, fromStatus);
            return statement.executeUpdate();
        }
    }

    private void appendFilters(StringBuilder sql,
                               List<Object> parameters,
                               String query,
                               String status,
                               String type) {
        if (status != null && !status.isBlank()) {
            sql.append(" where p.status = ?");
            parameters.add(status.trim());
        } else {
            sql.append(" where 1 = 1");
        }
        if (type != null && !type.isBlank()) {
            sql.append(" and p.type_code = ?");
            parameters.add(type.trim());
        }
        if (query == null || query.isBlank()) {
            return;
        }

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

    private void bind(PreparedStatement statement, List<Object> parameters) throws SQLException {
        for (int index = 0; index < parameters.size(); index++) {
            statement.setObject(index + 1, parameters.get(index));
        }
    }

    private boolean containsChinese(String value) {
        for (int index = 0; index < value.length(); index++) {
            if (Character.UnicodeScript.of(value.charAt(index)) == Character.UnicodeScript.HAN) {
                return true;
            }
        }
        return false;
    }

    private AdminPaperListItem mapListItem(ResultSet resultSet) throws SQLException {
        AdminPaperListItem item = new AdminPaperListItem();
        item.setId(resultSet.getLong("id"));
        item.setPaperNo(resultSet.getString("paper_no"));
        item.setTypeCode(resultSet.getString("type_code"));
        item.setTypeName(resultSet.getString("type_name"));
        item.setTitleZh(resultSet.getString("title_zh"));
        item.setTitleEn(resultSet.getString("title_en"));
        item.setSubmitterEmail(resultSet.getString("submitter_email"));
        item.setSubmitterName(resultSet.getString("submitter_name"));
        item.setAuthorNames(resultSet.getString("author_names"));
        item.setKeywordCount(resultSet.getLong("keyword_count"));
        item.setStatus(resultSet.getString("status"));
        item.setStatusName(resultSet.getString("status_name"));
        item.setSubmittedAt(resultSet.getTimestamp("submitted_at"));
        item.setDecision(resultSet.getString("decision"));
        item.setReviewCount(resultSet.getLong("review_count"));
        item.setAcceptVotes(resultSet.getLong("accept_votes"));
        item.setRejectVotes(resultSet.getLong("reject_votes"));
        return item;
    }

    private Review mapReview(ResultSet resultSet) throws SQLException {
        Review review = new Review();
        review.setId(resultSet.getLong("id"));
        review.setAssignmentId(resultSet.getLong("assignment_id"));
        review.setTopicConformity(resultSet.getString("topic_conformity"));
        review.setTopicCoverage(resultSet.getString("topic_coverage"));
        review.setInnovation(resultSet.getString("innovation"));
        review.setIntegrality(resultSet.getString("integrality"));
        review.setLiteraryPresentation(resultSet.getString("literary_presentation"));
        review.setTechnicalDepth(resultSet.getString("technical_depth"));
        review.setPresentationEnglish(resultSet.getString("presentation_english"));
        review.setOverallOrganization(resultSet.getString("overall_organization"));
        review.setRecommendation(resultSet.getString("recommendation"));
        review.setComments(resultSet.getString("comments"));
        review.setDetailQuality(resultSet.getBoolean("detail_quality"));
        review.setDetailMajorRewrite(resultSet.getBoolean("detail_major_rewrite"));
        review.setDetailWrongTopic(resultSet.getBoolean("detail_wrong_topic"));
        review.setDetailedComments(resultSet.getString("detailed_comments"));
        review.setSubmittedAt(resultSet.getTimestamp("submitted_at"));
        review.setUpdatedAt(resultSet.getTimestamp("updated_at"));
        return review;
    }
}
