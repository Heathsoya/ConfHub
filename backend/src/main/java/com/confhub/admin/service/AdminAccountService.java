package com.confhub.admin.service;

import com.confhub.admin.dto.ReviewerImportItem;
import com.confhub.admin.dto.ReviewerImportResult;
import com.confhub.admin.dto.ReviewerKeywordItem;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.db.SqlErrors;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.exception.DataAccessException;
import com.confhub.common.security.PasswordService;
import com.confhub.expert.dao.ExpertDao;
import com.confhub.expert.dto.ExpertListItem;
import com.confhub.expert.dto.SpeakerCreateRequest;
import com.confhub.mail.service.MailService;
import com.confhub.reviewer.dao.ReviewerKeywordDao;
import com.confhub.reviewer.dao.ReviewerProfileDao;
import com.confhub.reviewer.model.ReviewerKeyword;
import com.confhub.user.dao.UserDao;
import com.confhub.user.dao.UserProfileDao;
import com.confhub.user.dao.UserRoleDao;
import com.confhub.user.model.User;
import com.confhub.user.model.UserProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Service
public class AdminAccountService {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountService.class);

    private static final String ROLE_REVIEWER = "REVIEWER";
    private static final String ROLE_SPEAKER = "SPEAKER";
    private static final String EXPERT_TYPE_KEYNOTE = "KEYNOTE";
    private static final Set<String> GENDERS = Set.of("MALE", "FEMALE", "OTHER");

    private final JdbcHelper jdbcHelper;
    private final UserDao userDao;
    private final UserRoleDao userRoleDao;
    private final UserProfileDao userProfileDao;
    private final ReviewerProfileDao reviewerProfileDao;
    private final ReviewerKeywordDao reviewerKeywordDao;
    private final ExpertDao expertDao;
    private final PasswordService passwordService;
    private final MailService mailService;

    public AdminAccountService(JdbcHelper jdbcHelper,
                               UserDao userDao,
                               UserRoleDao userRoleDao,
                               UserProfileDao userProfileDao,
                               ReviewerProfileDao reviewerProfileDao,
                               ReviewerKeywordDao reviewerKeywordDao,
                               ExpertDao expertDao,
                               PasswordService passwordService,
                               MailService mailService) {
        this.jdbcHelper = jdbcHelper;
        this.userDao = userDao;
        this.userRoleDao = userRoleDao;
        this.userProfileDao = userProfileDao;
        this.reviewerProfileDao = reviewerProfileDao;
        this.reviewerKeywordDao = reviewerKeywordDao;
        this.expertDao = expertDao;
        this.passwordService = passwordService;
        this.mailService = mailService;
    }

    public List<ReviewerImportResult> importReviewers(List<ReviewerImportItem> items) {
        if (items == null || items.isEmpty()) {
            throw new BusinessException(400, "导入列表不能为空");
        }

        List<ReviewerImportResult> results = new ArrayList<>(items.size());
        for (int index = 0; index < items.size(); index++) {
            ReviewerImportItem item = items.get(index);
            int row = index + 1;
            String email = item == null ? null : normalizeEmail(item.getEmail());

            try {
                String message = jdbcHelper.inTransaction(
                        connection -> importReviewer(connection, item, email));
                results.add(new ReviewerImportResult(row, email, true, message));
            } catch (BusinessException e) {
                results.add(new ReviewerImportResult(row, email, false, e.getMessage()));
            } catch (DataAccessException e) {
                if (SqlErrors.isUniqueViolation(e)) {
                    results.add(new ReviewerImportResult(row, email, false, "邮箱或角色已存在"));
                } else {
                    log.error("导入评审专家失败: {}", email, e);
                    results.add(new ReviewerImportResult(row, email, false, "数据库操作失败"));
                }
            } catch (RuntimeException e) {
                log.error("导入评审专家失败: {}", email, e);
                results.add(new ReviewerImportResult(row, email, false, "导入失败"));
            }
        }
        return results;
    }

    private String importReviewer(Connection connection,
                                  ReviewerImportItem item,
                                  String email) throws SQLException {
        validate(item, email);

        int maxPapers = item.getMaxPapers() == null ? 5 : item.getMaxPapers();
        if (maxPapers < 0) {
            throw new BusinessException(400, "可评审论文数不能为负数");
        }
        List<ReviewerKeyword> keywords = normalizeKeywords(item.getKeywords());

        Optional<User> existing = userDao.findByEmail(connection, email);
        if (existing.isPresent()) {
            User user = existing.get();
            List<String> roles = userRoleDao.findRoles(connection, user.getId());
            if (roles.contains(ROLE_REVIEWER)) {
                throw new BusinessException(409, "该邮箱已是评审专家");
            }

            userRoleDao.insert(connection, user.getId(), ROLE_REVIEWER);
            reviewerProfileDao.insert(connection, user.getId(), maxPapers, true);
            reviewerKeywordDao.insertBatch(connection, user.getId(), keywords);
            if (userProfileDao.findByUserId(connection, user.getId()).isEmpty()) {
                userProfileDao.insertFull(connection, toProfile(user.getId(), item));
            }
            return "已为现有账号添加评审专家身份，使用原密码登录";
        }

        String rawPassword = passwordService.generate();
        long userId = userDao.insert(connection, email, passwordService.hash(rawPassword));
        userRoleDao.insert(connection, userId, ROLE_REVIEWER);
        userProfileDao.insertFull(connection, toProfile(userId, item));
        reviewerProfileDao.insert(connection, userId, maxPapers, true);
        reviewerKeywordDao.insertBatch(connection, userId, keywords);
        mailService.sendAccountPassword(connection, email, rawPassword, userId, "REVIEWER_ACCOUNT");
        return "已创建账号，初始密码见模拟邮箱";
    }

    public ExpertListItem createSpeaker(SpeakerCreateRequest request) {
        String email = normalizeEmail(request.getEmail());
        int displayOrder = request.getDisplayOrder() == null ? 0 : request.getDisplayOrder();

        try {
            return jdbcHelper.inTransaction(
                    connection -> createSpeaker(connection, request, email, displayOrder));
        } catch (DataAccessException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new BusinessException(409, "邮箱或专家记录已存在");
            }
            throw e;
        }
    }

    private ExpertListItem createSpeaker(Connection connection,
                                         SpeakerCreateRequest request,
                                         String email,
                                         int displayOrder) throws SQLException {
        validateSpeaker(request, email);
        if (displayOrder < 0) {
            throw new BusinessException(400, "展示顺序不能为负数");
        }

        Optional<User> existing = userDao.findByEmail(connection, email);
        if (existing.isPresent()) {
            User user = existing.get();
            List<String> roles = userRoleDao.findRoles(connection, user.getId());
            if (roles.contains(ROLE_SPEAKER) || expertDao.existsByUserId(connection, user.getId())) {
                throw new BusinessException(409, "该邮箱已是报告专家");
            }

            UserProfile existingProfile = userProfileDao.findByUserId(connection, user.getId()).orElse(null);
            String expertName = existingProfile != null
                    && existingProfile.getRealName() != null
                    && !existingProfile.getRealName().isBlank()
                    ? existingProfile.getRealName()
                    : request.getName().trim();

            userRoleDao.insert(connection, user.getId(), ROLE_SPEAKER);
            long expertId = insertSpeakerExpert(connection, user.getId(), expertName, request, displayOrder);
            if (existingProfile == null) {
                userProfileDao.insertFull(connection, toProfile(user.getId(), request));
            }
            return buildExpertItem(connection, expertId, user.getId(), email, displayOrder, expertName);
        }

        String rawPassword = passwordService.generate();
        long userId = userDao.insert(connection, email, passwordService.hash(rawPassword));
        userRoleDao.insert(connection, userId, ROLE_SPEAKER);
        userProfileDao.insertFull(connection, toProfile(userId, request));
        long expertId = insertSpeakerExpert(connection, userId, request.getName().trim(), request, displayOrder);
        mailService.sendAccountPassword(connection, email, rawPassword, userId, "SPEAKER_ACCOUNT");
        return buildExpertItem(connection, expertId, userId, email, displayOrder, request.getName().trim());
    }

    private long insertSpeakerExpert(Connection connection,
                                     long userId,
                                     String name,
                                     SpeakerCreateRequest request,
                                     int displayOrder) throws SQLException {
        return expertDao.insertFull(connection, userId, EXPERT_TYPE_KEYNOTE, name,
                blankToNull(request.getGender()),
                blankToNull(request.getWorkUnit()),
                blankToNull(request.getAddress()),
                blankToNull(request.getPostalCode()),
                blankToNull(request.getPersonalWebsite()),
                blankToNull(request.getBio()),
                blankToNull(request.getPhotoPath()),
                displayOrder);
    }

    public List<ExpertListItem> listSpeakers() {
        return jdbcHelper.withConnection(connection -> expertDao.findKeynotes(connection));
    }

    private ExpertListItem buildExpertItem(Connection connection,
                                           long expertId,
                                           long userId,
                                           String email,
                                           int displayOrder,
                                           String fallbackName) throws SQLException {
        UserProfile profile = userProfileDao.findByUserId(connection, userId).orElse(null);

        ExpertListItem item = new ExpertListItem();
        item.setExpertId(expertId);
        item.setUserId(userId);
        item.setEmail(email);
        item.setRealName(profile != null && profile.getRealName() != null && !profile.getRealName().isBlank()
                ? profile.getRealName() : fallbackName);
        item.setWorkUnit(profile != null && profile.getWorkUnit() != null ? profile.getWorkUnit() : "");
        item.setDisplayOrder(displayOrder);
        return item;
    }

    private void validate(ReviewerImportItem item, String email) {
        if (item == null) {
            throw new BusinessException(400, "导入项不能为空");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new BusinessException(400, "邮箱格式不正确");
        }
        if (item.getName() == null || item.getName().isBlank()) {
            throw new BusinessException(400, "姓名不能为空");
        }
        if (item.getName().trim().length() > 100) {
            throw new BusinessException(400, "姓名过长");
        }
        if (item.getGender() != null && !item.getGender().isBlank()
                && !GENDERS.contains(item.getGender())) {
            throw new BusinessException(400, "性别取值不合法");
        }
        if (item.getWorkUnit() != null && item.getWorkUnit().length() > 200) {
            throw new BusinessException(400, "工作单位过长");
        }
        if (item.getAddress() != null && item.getAddress().length() > 300) {
            throw new BusinessException(400, "地址过长");
        }
        if (item.getPostalCode() != null && item.getPostalCode().length() > 20) {
            throw new BusinessException(400, "邮编过长");
        }
        if (item.getPersonalWebsite() != null && item.getPersonalWebsite().length() > 300) {
            throw new BusinessException(400, "个人主页过长");
        }
        if (item.getBio() != null && item.getBio().length() > 2000) {
            throw new BusinessException(400, "简介过长");
        }
    }

    private void validateSpeaker(SpeakerCreateRequest request, String email) {
        if (request == null) {
            throw new BusinessException(400, "请求不能为空");
        }
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new BusinessException(400, "邮箱格式不正确");
        }
        if (request.getName() == null || request.getName().isBlank()) {
            throw new BusinessException(400, "姓名不能为空");
        }
        if (request.getName().trim().length() > 100) {
            throw new BusinessException(400, "姓名过长");
        }
        if (request.getGender() != null && !request.getGender().isBlank()
                && !GENDERS.contains(request.getGender())) {
            throw new BusinessException(400, "性别取值不合法");
        }
        if (request.getWorkUnit() != null && request.getWorkUnit().length() > 200) {
            throw new BusinessException(400, "工作单位过长");
        }
        if (request.getAddress() != null && request.getAddress().length() > 300) {
            throw new BusinessException(400, "地址过长");
        }
        if (request.getPostalCode() != null && request.getPostalCode().length() > 20) {
            throw new BusinessException(400, "邮编过长");
        }
        if (request.getPersonalWebsite() != null && request.getPersonalWebsite().length() > 300) {
            throw new BusinessException(400, "个人主页过长");
        }
        if (request.getBio() != null && request.getBio().length() > 2000) {
            throw new BusinessException(400, "简介过长");
        }
        if (request.getPhotoPath() != null && request.getPhotoPath().length() > 500) {
            throw new BusinessException(400, "照片地址过长");
        }
    }

    private UserProfile toProfile(long userId, ReviewerImportItem item) {
        UserProfile profile = new UserProfile();
        profile.setUserId(userId);
        profile.setRealName(item.getName().trim());
        profile.setGender(blankToNull(item.getGender()));
        profile.setWorkUnit(blankToNull(item.getWorkUnit()));
        profile.setAddress(blankToNull(item.getAddress()));
        profile.setPostalCode(blankToNull(item.getPostalCode()));
        profile.setPersonalWebsite(blankToNull(item.getPersonalWebsite()));
        profile.setBio(blankToNull(item.getBio()));
        profile.setPhotoPath(blankToNull(item.getPhotoPath()));
        return profile;
    }

    private UserProfile toProfile(long userId, SpeakerCreateRequest request) {
        UserProfile profile = new UserProfile();
        profile.setUserId(userId);
        profile.setRealName(request.getName().trim());
        profile.setGender(blankToNull(request.getGender()));
        profile.setWorkUnit(blankToNull(request.getWorkUnit()));
        profile.setAddress(blankToNull(request.getAddress()));
        profile.setPostalCode(blankToNull(request.getPostalCode()));
        profile.setPersonalWebsite(blankToNull(request.getPersonalWebsite()));
        profile.setBio(blankToNull(request.getBio()));
        profile.setPhotoPath(blankToNull(request.getPhotoPath()));
        return profile;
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

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String blankToNull(String value) {
        return trimToNull(value);
    }
}
