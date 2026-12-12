package com.confhub.reviewer.bidding.service;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.reviewer.bidding.dao.ReviewBiddingDao;
import com.confhub.reviewer.bidding.dto.BidRequest;
import com.confhub.reviewer.bidding.dto.ConflictRequest;
import com.confhub.reviewer.bidding.dto.ReviewBiddingItem;
import com.confhub.user.dao.UserDao;
import com.confhub.user.model.User;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class ReviewBiddingService {

    private static final Set<String> PREFERENCES =
            Set.of("EAGER", "WILLING", "NEUTRAL", "RELUCTANT");
    private static final Set<String> BIDDABLE_STATUSES =
            Set.of("SUBMITTED", "REVIEW_RETURNED");

    private final JdbcHelper jdbcHelper;
    private final ReviewBiddingDao reviewBiddingDao;
    private final UserDao userDao;

    public ReviewBiddingService(JdbcHelper jdbcHelper,
                                ReviewBiddingDao reviewBiddingDao,
                                UserDao userDao) {
        this.jdbcHelper = jdbcHelper;
        this.reviewBiddingDao = reviewBiddingDao;
        this.userDao = userDao;
    }

    public List<ReviewBiddingItem> list(long reviewerId) {
        return jdbcHelper.withConnection(connection ->
                reviewBiddingDao.findEligiblePapers(
                        connection, reviewerId, requireEmail(connection, reviewerId)));
    }

    public void putBid(long reviewerId, long paperId, BidRequest request) {
        if (request == null || request.preference() == null
                || request.preference().isBlank()) {
            throw new BusinessException(400, "竞标偏好不能为空");
        }
        String preference = request.preference().trim().toUpperCase(Locale.ROOT);
        if (!PREFERENCES.contains(preference)) {
            throw new BusinessException(400, "竞标偏好不合法");
        }
        String note = trimToNull(request.note());
        if (note != null && note.length() > 500) {
            throw new BusinessException(400, "竞标备注过长");
        }

        jdbcHelper.inTransaction(connection -> {
            String email = requireEmail(connection, reviewerId);
            requireBiddable(connection, reviewerId, email, paperId);
            Optional<ReviewBiddingDao.BidState> existing =
                    reviewBiddingDao.findBid(connection, paperId, reviewerId);
            if (existing.isPresent()) {
                reviewBiddingDao.updateBid(connection, paperId, reviewerId, preference, note);
            } else {
                reviewBiddingDao.insertBid(connection, paperId, reviewerId, preference, note);
            }
            return null;
        });
    }

    public void deleteBid(long reviewerId, long paperId) {
        jdbcHelper.inTransaction(connection -> {
            reviewBiddingDao.deleteBid(connection, paperId, reviewerId);
            return null;
        });
    }

    public void declareConflict(long reviewerId, long paperId, ConflictRequest request) {
        String reason = request == null ? null : trimToNull(request.reason());
        if (reason == null) {
            throw new BusinessException(400, "利益冲突原因不能为空");
        }
        if (reason.length() > 500) {
            throw new BusinessException(400, "利益冲突原因过长");
        }

        jdbcHelper.inTransaction(connection -> {
            String email = requireEmail(connection, reviewerId);
            requireBiddable(connection, reviewerId, email, paperId);
            Optional<String> existing =
                    reviewBiddingDao.findConflictReason(connection, paperId, reviewerId);
            if (existing.isPresent()) {
                reviewBiddingDao.updateConflict(
                        connection, paperId, reviewerId, reason, reviewerId);
            } else {
                reviewBiddingDao.insertConflict(
                        connection, paperId, reviewerId, reason, reviewerId);
            }
            return null;
        });
    }

    public void withdrawConflict(long reviewerId, long paperId) {
        jdbcHelper.inTransaction(connection -> {
            reviewBiddingDao.deleteConflict(connection, paperId, reviewerId);
            return null;
        });
    }

    private void requireBiddable(java.sql.Connection connection,
                                 long reviewerId,
                                 String email,
                                 long paperId) throws java.sql.SQLException {
        ReviewBiddingDao.BiddablePaper paper = reviewBiddingDao
                .findBiddablePaper(connection, paperId, email)
                .orElseThrow(() -> new BusinessException(404, "论文不存在"));
        if (!BIDDABLE_STATUSES.contains(paper.status())) {
            throw new BusinessException(409, "该论文当前不可竞标");
        }
        if (paper.submitterId() == reviewerId || paper.authorConflict()) {
            throw new BusinessException(400, "不能对本人参与的论文竞标或声明冲突");
        }
        if (!userDao.findById(connection, reviewerId).map(User::getEmail).isPresent()) {
            throw new BusinessException(404, "评审专家不存在");
        }
    }

    private String requireEmail(java.sql.Connection connection, long reviewerId)
            throws java.sql.SQLException {
        return userDao.findById(connection, reviewerId)
                .map(User::getEmail)
                .orElseThrow(() -> new BusinessException(404, "评审专家不存在"));
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
