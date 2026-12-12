package com.confhub.user.service;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.expert.dao.ExpertDao;
import com.confhub.user.dao.UserProfileDao;
import com.confhub.user.dto.ProfileResponse;
import com.confhub.user.dto.ProfileUpdateRequest;
import com.confhub.user.model.UserProfile;
import org.springframework.stereotype.Service;

@Service
public class ProfileService {

    private final JdbcHelper jdbcHelper;
    private final UserProfileDao userProfileDao;
    private final ExpertDao expertDao;

    public ProfileService(JdbcHelper jdbcHelper, UserProfileDao userProfileDao, ExpertDao expertDao) {
        this.jdbcHelper = jdbcHelper;
        this.userProfileDao = userProfileDao;
        this.expertDao = expertDao;
    }

    public ProfileResponse get(long userId) {
        return jdbcHelper.withConnection(connection -> userProfileDao.findByUserId(connection, userId)
                .map(ProfileResponse::from)
                .orElseThrow(() -> new BusinessException(404, "个人资料不存在")));
    }

    public ProfileResponse update(long userId, ProfileUpdateRequest request) {
        UserProfile profile = toProfile(userId, request);
        jdbcHelper.inTransaction(connection -> {
            userProfileDao.update(connection, profile);
            // 报告专家（关联 experts 表）的公开资料同步更新
            expertDao.syncFromProfile(connection, profile);
            return null;
        });
        return get(userId);
    }

    private UserProfile toProfile(long userId, ProfileUpdateRequest request) {
        UserProfile profile = new UserProfile();
        profile.setUserId(userId);
        profile.setRealName(request.getRealName());
        profile.setNamePinyin(request.getNamePinyin());
        profile.setGender(request.getGender());
        profile.setEducation(request.getEducation());
        profile.setTitle(request.getTitle());
        profile.setPhone(request.getPhone());
        profile.setWorkUnit(request.getWorkUnit());
        profile.setPostalCode(request.getPostalCode());
        profile.setAddress(request.getAddress());
        profile.setPersonalWebsite(request.getPersonalWebsite());
        profile.setBio(request.getBio());
        profile.setPhotoPath(request.getPhotoPath());
        return profile;
    }
}
