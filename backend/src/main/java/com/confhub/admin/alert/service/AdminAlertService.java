package com.confhub.admin.alert.service;

import com.confhub.admin.alert.dao.AdminAlertDao;
import com.confhub.admin.alert.dto.AdminAlertItem;
import com.confhub.common.api.PageResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdminAlertService {

    private final JdbcHelper jdbcHelper;
    private final AdminAlertDao adminAlertDao;

    public AdminAlertService(JdbcHelper jdbcHelper, AdminAlertDao adminAlertDao) {
        this.jdbcHelper = jdbcHelper;
        this.adminAlertDao = adminAlertDao;
    }

    public PageResponse<AdminAlertItem> list(boolean unreadOnly, int page, int size) {
        validatePage(page, size);
        int offset = (page - 1) * size;
        return jdbcHelper.withConnection(connection -> {
            long total = adminAlertDao.count(connection, unreadOnly);
            List<AdminAlertItem> items = adminAlertDao.findPage(
                    connection, unreadOnly, size, offset);
            return PageResponse.of(items, total, page, size);
        });
    }

    public void markRead(long id) {
        jdbcHelper.inTransaction(connection -> {
            if (adminAlertDao.markRead(connection, id) == 0) {
                throw new BusinessException(404, "提醒不存在");
            }
            return null;
        });
    }

    private void validatePage(int page, int size) {
        if (page < 1) {
            throw new BusinessException(400, "页码必须大于 0");
        }
        if (size < 1 || size > 100) {
            throw new BusinessException(400, "每页数量应为 1-100");
        }
    }
}
