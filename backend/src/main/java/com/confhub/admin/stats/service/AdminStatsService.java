package com.confhub.admin.stats.service;

import com.confhub.admin.stats.dao.AdminStatsDao;
import com.confhub.admin.stats.dto.AdminStatsResponse;
import com.confhub.common.db.JdbcHelper;
import org.springframework.stereotype.Service;

@Service
public class AdminStatsService {

    private final JdbcHelper jdbcHelper;
    private final AdminStatsDao adminStatsDao;

    public AdminStatsService(JdbcHelper jdbcHelper, AdminStatsDao adminStatsDao) {
        this.jdbcHelper = jdbcHelper;
        this.adminStatsDao = adminStatsDao;
    }

    public AdminStatsResponse stats() {
        return jdbcHelper.withConnection(connection -> {
            AdminStatsResponse response = new AdminStatsResponse();
            response.setSubmissionTrend(adminStatsDao.findTrend(connection));
            response.setDecisionStats(adminStatsDao.findDecisionStats(connection));
            response.setReviewerLoad(adminStatsDao.findReviewerLoad(connection));
            return response;
        });
    }
}
