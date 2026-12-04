package com.confhub.user.service;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.user.dao.UserProfileDao;
import com.confhub.user.dto.ProfileResponse;
import com.confhub.user.dto.ProfileUpdateRequest;
import com.confhub.user.model.UserProfile;
import org.springframework.stereotype.Service;

@Service
public class ProfileService {

    private final JdbcHelper jdbcHelper;
    private final UserProfileDao userProfileDao;

    public ProfileService(JdbcHelper jdbcHelper, UserProfileDao userProfileDao) {
        this.jdbcHelper = jdbcHelper;
        this.userProfileDao = userProfileDao;
    }

    public ProfileResponse get(long userId) {
        return jdbcHelper.withConnection(connection -> userProfileDao.findByUserId(connection, userId)
                .map(ProfileResponse::from)
                .orElseThrow(() -> new BusinessException(404, "个人资料不存在")));
    }

    public ProfileResponse update(long userId, ProfileUpdateRequest request) {
        jdbcHelper.withConnection(connection -> {
            userProfileDao.update(connection, toProfile(userId, request));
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
        return profile;
    }
}
