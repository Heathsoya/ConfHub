package com.confhub.reviewer.service;

import com.confhub.admin.dto.ReviewerKeywordItem;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.expert.dao.ExpertDao;
import com.confhub.reviewer.dao.ReviewerKeywordDao;
import com.confhub.reviewer.dao.ReviewerProfileDao;
import com.confhub.reviewer.dto.ReviewerProfileResponse;
import com.confhub.reviewer.dto.ReviewerProfileUpdateRequest;
import com.confhub.reviewer.model.ReviewerKeyword;
import com.confhub.reviewer.model.ReviewerProfile;
import com.confhub.user.dao.UserDao;
import com.confhub.user.dao.UserProfileDao;
import com.confhub.user.dao.UserRoleDao;
import com.confhub.user.model.User;
import com.confhub.user.model.UserProfile;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReviewerService {

    private static final String ROLE_REVIEWER = "REVIEWER";
    private static final int DEFAULT_MAX_PAPERS = 5;

    private final JdbcHelper jdbcHelper;
    private final UserDao userDao;
    private final UserRoleDao userRoleDao;
    private final UserProfileDao userProfileDao;
    private final ReviewerProfileDao reviewerProfileDao;
    private final ReviewerKeywordDao reviewerKeywordDao;
    private final ExpertDao expertDao;

    public ReviewerService(JdbcHelper jdbcHelper,
                           UserDao userDao,
                           UserRoleDao userRoleDao,
                           UserProfileDao userProfileDao,
                           ReviewerProfileDao reviewerProfileDao,
                           ReviewerKeywordDao reviewerKeywordDao,
                           ExpertDao expertDao) {
        this.jdbcHelper = jdbcHelper;
        this.userDao = userDao;
        this.userRoleDao = userRoleDao;
        this.userProfileDao = userProfileDao;
        this.reviewerProfileDao = reviewerProfileDao;
        this.reviewerKeywordDao = reviewerKeywordDao;
        this.expertDao = expertDao;
    }

    public void apply(long userId) {
        jdbcHelper.inTransaction(connection -> {
            User user = userDao.findById(connection, userId)
                    .orElseThrow(() -> new BusinessException(401, "登录已失效"));
            if (!user.isEnabled()) {
                throw new BusinessException(401, "账号已禁用");
            }

            List<String> roles = userRoleDao.findRoles(connection, userId);
            if (roles.contains(ROLE_REVIEWER)) {
                throw new BusinessException(409, "已是评审专家");
            }
            if (!expertDao.existsByUserId(connection, userId)) {
                throw new BusinessException(403, "只有报告专家可以申请成为评审专家");
            }

            userRoleDao.insert(connection, userId, ROLE_REVIEWER);
            reviewerProfileDao.insert(connection, userId, DEFAULT_MAX_PAPERS, true);
            return null;
        });
    }

    public ReviewerProfileResponse getProfile(long userId) {
        return jdbcHelper.withConnection(connection -> {
            User user = userDao.findById(connection, userId)
                    .orElseThrow(() -> new BusinessException(401, "登录已失效"));
            ReviewerProfile profile = reviewerProfileDao.findByUserId(connection, userId)
                    .orElseThrow(() -> new BusinessException(404, "评审资料不存在"));
            UserProfile userProfile = userProfileDao.findByUserId(connection, userId).orElse(null);
            List<ReviewerKeyword> keywords = reviewerKeywordDao.findByReviewer(connection, userId);

            ReviewerProfileResponse response = new ReviewerProfileResponse();
            response.setUserId(userId);
            response.setEmail(user.getEmail());
            response.setRealName(userProfile != null
                    && userProfile.getRealName() != null
                    && !userProfile.getRealName().isBlank()
                    ? userProfile.getRealName() : user.getEmail());
            response.setWorkUnit(userProfile != null && userProfile.getWorkUnit() != null
                    ? userProfile.getWorkUnit() : "");
            response.setMaxPapers(profile.getMaxPapers());
            response.setAvailable(profile.isAvailable());
            response.setKeywords(toKeywordItems(keywords));
            return response;
        });
    }

    public ReviewerProfileResponse updateProfile(long userId, ReviewerProfileUpdateRequest request) {
        if (request == null) {
            throw new BusinessException(400, "请求不能为空");
        }
        boolean available = request.getAvailable() == null || request.getAvailable();
        List<ReviewerKeyword> keywords = normalizeKeywords(request.getKeywords());

        jdbcHelper.inTransaction(connection -> {
            reviewerProfileDao.findByUserId(connection, userId)
                    .orElseThrow(() -> new BusinessException(404, "评审资料不存在"));
            reviewerProfileDao.updateAvailability(connection, userId, available);
            reviewerKeywordDao.deleteByReviewer(connection, userId);
            reviewerKeywordDao.insertBatch(connection, userId, keywords);
            return null;
        });

        return getProfile(userId);
    }

    private List<ReviewerKeywordItem> toKeywordItems(List<ReviewerKeyword> keywords) {
        List<ReviewerKeywordItem> items = new ArrayList<>(keywords.size());
        for (ReviewerKeyword keyword : keywords) {
            ReviewerKeywordItem item = new ReviewerKeywordItem();
            item.setKeywordZh(keyword.getKeywordZh());
            item.setKeywordEn(keyword.getKeywordEn());
            items.add(item);
        }
        return items;
    }

    private List<ReviewerKeyword> normalizeKeywords(List<ReviewerKeywordItem> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }

        Map<String, ReviewerKeyword> unique = new LinkedHashMap<>();
        for (ReviewerKeywordItem item : items) {
            if (item == null) {
                continue;
            }
            String zh = trimToNull(item.getKeywordZh());
            String en = trimToNull(item.getKeywordEn());
            if (zh == null && en == null) {
                continue;
            }
            if ((zh != null && zh.length() > 100) || (en != null && en.length() > 100)) {
                throw new BusinessException(400, "关键词过长");
            }

            String key = (zh == null ? "" : zh.toLowerCase(Locale.ROOT))
                    + " "
                    + (en == null ? "" : en.toLowerCase(Locale.ROOT));
            if (unique.containsKey(key)) {
                continue;
            }

            ReviewerKeyword keyword = new ReviewerKeyword();
            keyword.setKeywordZh(zh);
            keyword.setKeywordEn(en);
            unique.put(key, keyword);
        }
        return new ArrayList<>(unique.values());
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
