package com.confhub.portal.service;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.db.SqlErrors;
import com.confhub.common.exception.BusinessException;
import com.confhub.common.exception.DataAccessException;
import com.confhub.content.storage.ContentFileStorage;
import com.confhub.portal.dao.PublicContentDao;
import com.confhub.portal.dto.CfpResponse;
import com.confhub.portal.dto.ContentFileRef;
import com.confhub.portal.dto.ConferenceInfoResponse;
import com.confhub.portal.dto.ExpertItem;
import com.confhub.portal.dto.HomeResponse;
import com.confhub.portal.dto.MaterialItem;
import com.confhub.portal.dto.NoticeItem;
import com.confhub.portal.dto.RegistrationRequest;
import com.confhub.portal.dto.RegistrationResponse;
import com.confhub.portal.dto.ReportItem;
import com.confhub.portal.dto.ScheduleItem;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class PublicContentService {

    private static final Set<String> ATTENDEE_TYPES =
            Set.of("GENERAL", "STUDENT", "AUTHOR", "EXPERT");

    private final JdbcHelper jdbcHelper;
    private final PublicContentDao publicContentDao;
    private final ContentFileStorage contentFileStorage;

    public PublicContentService(JdbcHelper jdbcHelper,
                                PublicContentDao publicContentDao,
                                ContentFileStorage contentFileStorage) {
        this.jdbcHelper = jdbcHelper;
        this.publicContentDao = publicContentDao;
        this.contentFileStorage = contentFileStorage;
    }

    public HomeResponse home() {
        return jdbcHelper.withConnection(connection -> {
            ConferenceInfoResponse conference = publicContentDao.findConference(connection).orElse(null);
            return new HomeResponse(
                    conference,
                    publicContentDao.findOrganizers(connection),
                    publicContentDao.findImportantDates(connection),
                    publicContentDao.findNotices(connection, true));
        });
    }

    public CfpResponse cfp() {
        return jdbcHelper.withConnection(connection -> {
            ConferenceInfoResponse conference = publicContentDao.findConference(connection).orElse(null);
            return new CfpResponse(
                    conference,
                    publicContentDao.findImportantDates(connection),
                    publicContentDao.findTopics(connection),
                    publicContentDao.findMaterials(connection));
        });
    }

    public List<ExpertItem> experts(String type) {
        return jdbcHelper.withConnection(
                connection -> publicContentDao.findExperts(connection, type));
    }

    public List<ReportItem> reports() {
        return jdbcHelper.withConnection(publicContentDao::findReports);
    }

    public List<ScheduleItem> schedule() {
        return jdbcHelper.withConnection(publicContentDao::findSchedule);
    }

    public List<NoticeItem> notices() {
        return jdbcHelper.withConnection(
                connection -> publicContentDao.findNotices(connection, false));
    }

    public List<MaterialItem> materials() {
        return jdbcHelper.withConnection(publicContentDao::findMaterials);
    }

    public RegistrationResponse register(RegistrationRequest request) {
        if (request == null) {
            throw new BusinessException(400, "报名信息不能为空");
        }
        if (request.name() == null || request.name().isBlank()
                || request.email() == null || request.email().isBlank()) {
            throw new BusinessException(400, "姓名和邮箱不能为空");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String attendeeType = normalizeAttendeeType(request.attendeeType());

        try {
            long id = jdbcHelper.inTransaction(connection ->
                    publicContentDao.insertRegistration(connection, request, email, attendeeType));
            return jdbcHelper.withConnection(connection -> new RegistrationResponse(
                    id, email, publicContentDao.findRegistrationCreatedAt(connection, id)));
        } catch (DataAccessException e) {
            if (SqlErrors.isUniqueViolation(e)) {
                throw new BusinessException(409, "该邮箱已报名");
            }
            throw e;
        }
    }

    public PublicFile materialFile(long id) {
        return jdbcHelper.withConnection(connection ->
                loadFile(publicContentDao.findMaterialFile(connection, id)));
    }

    public PublicFile noticePdf(long id) {
        return jdbcHelper.withConnection(connection ->
                loadFile(publicContentDao.findNoticePdf(connection, id)));
    }

    public PublicFile reportPpt(long id) {
        return jdbcHelper.withConnection(connection ->
                loadFile(publicContentDao.findReportPpt(connection, id)));
    }

    public PublicFile expertPhoto(long id) {
        return jdbcHelper.withConnection(connection ->
                loadFile(publicContentDao.findExpertPhoto(connection, id)));
    }

    public PublicFile organizerLogo(long id) {
        return jdbcHelper.withConnection(connection ->
                loadFile(publicContentDao.findOrganizerLogo(connection, id)));
    }

    private PublicFile loadFile(Optional<ContentFileRef> ref) {
        ContentFileRef file = ref.orElseThrow(() -> new BusinessException(404, "文件不存在"));
        try {
            Resource resource = contentFileStorage.load(file.storedPath());
            return new PublicFile(file.fileName(), resource);
        } catch (IOException e) {
            throw new BusinessException(404, "文件不存在");
        }
    }

    private String normalizeAttendeeType(String value) {
        if (value == null || value.isBlank()) {
            return "GENERAL";
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!ATTENDEE_TYPES.contains(normalized)) {
            throw new BusinessException(400, "报名类型不合法");
        }
        return normalized;
    }

    public record PublicFile(String fileName, Resource resource) {
    }
}
