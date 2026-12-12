package com.confhub.admin.content.service;

import com.confhub.admin.content.dao.AdminContentDao;
import com.confhub.admin.content.dto.ConferenceUpdateRequest;
import com.confhub.admin.content.dto.DateRequest;
import com.confhub.admin.content.dto.ScheduleRequest;
import com.confhub.admin.content.dto.TopicRequest;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.db.SqlErrors;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.exception.DataAccessException;
import com.confhub.portal.dao.PublicContentDao;
import com.confhub.portal.dto.ConferenceInfoResponse;
import com.confhub.portal.dto.ImportantDateItem;
import com.confhub.portal.dto.ScheduleItem;
import com.confhub.portal.dto.TopicItem;
import org.springframework.stereotype.Service;

import java.sql.Date;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AdminContentService {

    private static final Set<String> SCHEDULE_TYPES = Set.of("SESSION", "ACCOMMODATION", "OTHER");

    private final JdbcHelper jdbcHelper;
    private final PublicContentDao publicContentDao;
    private final AdminContentDao adminContentDao;

    public AdminContentService(JdbcHelper jdbcHelper,
                               PublicContentDao publicContentDao,
                               AdminContentDao adminContentDao) {
        this.jdbcHelper = jdbcHelper;
        this.publicContentDao = publicContentDao;
        this.adminContentDao = adminContentDao;
    }

    public ConferenceInfoResponse getConference() {
        return jdbcHelper.withConnection(connection ->
                publicContentDao.findConference(connection).orElse(null));
    }

    public ConferenceInfoResponse updateConference(ConferenceUpdateRequest request) {
        jdbcHelper.inTransaction(connection -> {
            if (adminContentDao.updateConference(connection, request) == 0) {
                throw new BusinessException(404, "会议信息不存在");
            }
            return null;
        });
        return getConference();
    }

    public List<ImportantDateItem> listDates() {
        return jdbcHelper.withConnection(publicContentDao::findImportantDates);
    }

    public void createDate(DateRequest request) {
        Timestamp startAt = parseTimestamp(request.startAt(), "开始时间");
        Timestamp endAt = parseTimestamp(request.endAt(), "结束时间");
        requirePeriod(startAt, endAt);
        try {
            jdbcHelper.inTransaction(connection -> {
                adminContentDao.insertDate(connection,
                        normalizeCode(request.code()), request.title().trim(),
                        startAt, endAt, order(request.displayOrder()));
                return null;
            });
        } catch (DataAccessException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new BusinessException(409, "日期编码已存在");
            }
            throw e;
        }
    }

    public void updateDate(long id, DateRequest request) {
        Timestamp startAt = parseTimestamp(request.startAt(), "开始时间");
        Timestamp endAt = parseTimestamp(request.endAt(), "结束时间");
        requirePeriod(startAt, endAt);
        try {
            jdbcHelper.inTransaction(connection -> {
                if (adminContentDao.updateDate(connection, id,
                        normalizeCode(request.code()), request.title().trim(),
                        startAt, endAt, order(request.displayOrder())) == 0) {
                    throw new BusinessException(404, "重要日期不存在");
                }
                return null;
            });
        } catch (DataAccessException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new BusinessException(409, "日期编码已存在");
            }
            throw e;
        }
    }

    public void deleteDate(long id) {
        jdbcHelper.inTransaction(connection -> {
            if (adminContentDao.deleteDate(connection, id) == 0) {
                throw new BusinessException(404, "重要日期不存在");
            }
            return null;
        });
    }

    public List<TopicItem> listTopics() {
        return jdbcHelper.withConnection(publicContentDao::findTopics);
    }

    public void createTopic(TopicRequest request) {
        int reportCount = validReportCount(request.reportCount());
        jdbcHelper.inTransaction(connection -> {
            adminContentDao.insertTopic(connection, request.name().trim(),
                    trimToNull(request.description()), reportCount,
                    order(request.displayOrder()));
            return null;
        });
    }

    public void updateTopic(long id, TopicRequest request) {
        int reportCount = validReportCount(request.reportCount());
        jdbcHelper.inTransaction(connection -> {
            if (adminContentDao.updateTopic(connection, id, request.name().trim(),
                    trimToNull(request.description()), reportCount,
                    order(request.displayOrder())) == 0) {
                throw new BusinessException(404, "专题不存在");
            }
            return null;
        });
    }

    private int validReportCount(Integer reportCount) {
        int value = reportCount == null ? 0 : reportCount;
        if (value < 0) {
            throw new BusinessException(400, "报告数量不能为负数");
        }
        return value;
    }

    public void deleteTopic(long id) {
        jdbcHelper.inTransaction(connection -> {
            if (adminContentDao.deleteTopic(connection, id) == 0) {
                throw new BusinessException(404, "专题不存在");
            }
            return null;
        });
    }

    public List<ScheduleItem> listSchedule() {
        return jdbcHelper.withConnection(publicContentDao::findSchedule);
    }

    public void createSchedule(ScheduleRequest request) {
        Date date = parseDate(request.itemDate(), "日期");
        Time start = parseTime(request.startTime(), "开始时间");
        Time end = parseTime(request.endTime(), "结束时间");
        requireTimePeriod(start, end);
        String type = normalizeScheduleType(request.itemType());
        jdbcHelper.inTransaction(connection -> {
            adminContentDao.insertSchedule(connection, date, start, end,
                    request.title().trim(), type, trimToNull(request.location()),
                    trimToNull(request.description()), order(request.displayOrder()));
            return null;
        });
    }

    public void updateSchedule(long id, ScheduleRequest request) {
        Date date = parseDate(request.itemDate(), "日期");
        Time start = parseTime(request.startTime(), "开始时间");
        Time end = parseTime(request.endTime(), "结束时间");
        requireTimePeriod(start, end);
        String type = normalizeScheduleType(request.itemType());
        jdbcHelper.inTransaction(connection -> {
            if (adminContentDao.updateSchedule(connection, id, date, start, end,
                    request.title().trim(), type, trimToNull(request.location()),
                    trimToNull(request.description()), order(request.displayOrder())) == 0) {
                throw new BusinessException(404, "日程不存在");
            }
            return null;
        });
    }

    public void deleteSchedule(long id) {
        jdbcHelper.inTransaction(connection -> {
            if (adminContentDao.deleteSchedule(connection, id) == 0) {
                throw new BusinessException(404, "日程不存在");
            }
            return null;
        });
    }

    private Timestamp parseTimestamp(String value, String label) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        try {
            if (trimmed.length() == 10) {
                trimmed = trimmed + " 00:00:00";
            }
            return Timestamp.valueOf(trimmed);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, label + "格式应为 YYYY-MM-DD HH:mm:ss");
        }
    }

    private Date parseDate(String value, String label) {
        try {
            return Date.valueOf(value.trim());
        } catch (RuntimeException e) {
            throw new BusinessException(400, label + "格式应为 YYYY-MM-DD");
        }
    }

    private Time parseTime(String value, String label) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        try {
            return Time.valueOf(trimmed.length() == 5 ? trimmed + ":00" : trimmed);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, label + "格式应为 HH:mm");
        }
    }

    private void requirePeriod(Timestamp start, Timestamp end) {
        if (start != null && end != null && end.before(start)) {
            throw new BusinessException(400, "结束时间不能早于开始时间");
        }
    }

    private void requireTimePeriod(Time start, Time end) {
        if (start != null && end != null && end.before(start)) {
            throw new BusinessException(400, "结束时间不能早于开始时间");
        }
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeScheduleType(String value) {
        String type = value == null || value.isBlank()
                ? "SESSION" : value.trim().toUpperCase(Locale.ROOT);
        if (!SCHEDULE_TYPES.contains(type)) {
            throw new BusinessException(400, "日程类型不合法");
        }
        return type;
    }

    private int order(Integer value) {
        return value == null ? 0 : value;
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
