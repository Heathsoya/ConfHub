package com.confhub.admin.registration.service;

import com.confhub.admin.registration.dao.AdminRegistrationDao;
import com.confhub.admin.registration.dto.AdminRegistrationItem;
import com.confhub.common.api.PageResponse;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

@Service
public class AdminRegistrationService {

    private static final DateTimeFormatter DATE_TIME =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final JdbcHelper jdbcHelper;
    private final AdminRegistrationDao adminRegistrationDao;

    public AdminRegistrationService(JdbcHelper jdbcHelper,
                                    AdminRegistrationDao adminRegistrationDao) {
        this.jdbcHelper = jdbcHelper;
        this.adminRegistrationDao = adminRegistrationDao;
    }

    public PageResponse<AdminRegistrationItem> list(String query,
                                                    String type,
                                                    int page,
                                                    int size) {
        validatePage(page, size);
        int offset = (page - 1) * size;
        return jdbcHelper.withConnection(connection -> {
            long total = adminRegistrationDao.count(connection, query, type);
            List<AdminRegistrationItem> items = adminRegistrationDao.findPage(
                    connection, query, type, size, offset);
            return PageResponse.of(items, total, page, size);
        });
    }

    public List<AdminRegistrationItem> export(String query, String type) {
        return jdbcHelper.withConnection(connection ->
                adminRegistrationDao.findForExport(connection, query, type));
    }

    public String toCsv(List<AdminRegistrationItem> items) {
        StringBuilder csv = new StringBuilder();
        csv.append('﻿');
        csv.append("姓名,邮箱,电话,工作单位,邮编,类型,备注,报名时间\r\n");
        for (AdminRegistrationItem item : items) {
            csv.append(csv(item.name())).append(',')
                    .append(csv(item.email())).append(',')
                    .append(csv(item.phone())).append(',')
                    .append(csv(item.workUnit())).append(',')
                    .append(csv(item.postalCode())).append(',')
                    .append(csv(typeLabel(item.attendeeType()))).append(',')
                    .append(csv(item.remark())).append(',')
                    .append(csv(item.createdAt() == null ? ""
                            : item.createdAt().toLocalDateTime().format(DATE_TIME)))
                    .append("\r\n");
        }
        return csv.toString();
    }

    private String typeLabel(String type) {
        if (type == null) {
            return "";
        }
        return switch (type.toUpperCase(Locale.ROOT)) {
            case "GENERAL" -> "普通参会";
            case "STUDENT" -> "学生";
            case "AUTHOR" -> "作者";
            case "EXPERT" -> "专家";
            default -> type;
        };
    }

    private String csv(String value) {
        String text = value == null ? "" : value;
        return "\"" + text.replace("\"", "\"\"") + "\"";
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
