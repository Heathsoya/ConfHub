package com.confhub.admin.content.service;

import com.confhub.admin.content.dao.AdminContentFileDao;
import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.content.storage.ContentFileStorage;
import com.confhub.portal.dao.PublicContentDao;
import com.confhub.portal.dto.ContentFileRef;
import com.confhub.portal.dto.ExpertItem;
import com.confhub.portal.dto.MaterialItem;
import com.confhub.portal.dto.NoticeItem;
import com.confhub.portal.dto.OrganizerItem;
import com.confhub.portal.dto.ReportItem;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

@Service
public class AdminContentFileService {

    private static final long MATERIAL_MAX = 20L * 1024 * 1024;
    private static final long NOTICE_MAX = 20L * 1024 * 1024;
    private static final long REPORT_MAX = 50L * 1024 * 1024;
    private static final long ORGANIZER_MAX = 2L * 1024 * 1024;
    private static final long EXPERT_MAX = 5L * 1024 * 1024;

    private static final Set<String> MATERIAL_EXT = Set.of("pdf", "doc", "docx", "zip");
    private static final Set<String> NOTICE_EXT = Set.of("pdf");
    private static final Set<String> REPORT_EXT = Set.of("ppt", "pptx", "pdf");
    private static final Set<String> ORGANIZER_EXT = Set.of("jpg", "jpeg", "png", "svg");
    private static final Set<String> EXPERT_EXT = Set.of("jpg", "jpeg", "png");

    private static final Set<String> ORGANIZER_TYPES = Set.of("HOST", "CO_ORGANIZER");
    private static final Set<String> REPORT_TYPES = Set.of("KEYNOTE", "SESSION");
    private static final Set<String> EXPERT_TYPES = Set.of("CHAIR", "COMMITTEE", "KEYNOTE");
    private static final Set<String> GENDERS = Set.of("MALE", "FEMALE", "OTHER");

    private final JdbcHelper jdbcHelper;
    private final PublicContentDao publicContentDao;
    private final AdminContentFileDao adminContentFileDao;
    private final ContentFileStorage storage;

    public AdminContentFileService(JdbcHelper jdbcHelper,
                                   PublicContentDao publicContentDao,
                                   AdminContentFileDao adminContentFileDao,
                                   ContentFileStorage storage) {
        this.jdbcHelper = jdbcHelper;
        this.publicContentDao = publicContentDao;
        this.adminContentFileDao = adminContentFileDao;
        this.storage = storage;
    }

    public List<OrganizerItem> organizers() {
        return jdbcHelper.withConnection(publicContentDao::findOrganizers);
    }

    public void createOrganizer(String name, String type, String websiteUrl,
                                Integer displayOrder, MultipartFile logo) {
        String organizerType = requireEnum("单位类型", type, ORGANIZER_TYPES);
        String title = requireText("单位名称", name);
        String logoPath = storeOptional("organizers", logo, ORGANIZER_EXT, ORGANIZER_MAX);
        try {
            jdbcHelper.inTransaction(connection -> {
                adminContentFileDao.insertOrganizer(connection, title, organizerType,
                        trimToNull(websiteUrl), order(displayOrder), logoPath);
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(logoPath);
            throw e;
        }
    }

    public void updateOrganizer(long id, String name, String type, String websiteUrl,
                                Integer displayOrder, MultipartFile logo) {
        String organizerType = requireEnum("单位类型", type, ORGANIZER_TYPES);
        String title = requireText("单位名称", name);
        String oldPath = existingFile(connection ->
                publicContentDao.findOrganizerLogo(connection, id)).map(ContentFileRef::storedPath)
                .orElse(null);
        String newPath = storeOptional("organizers", logo, ORGANIZER_EXT, ORGANIZER_MAX);
        try {
            jdbcHelper.inTransaction(connection -> {
                if (adminContentFileDao.updateOrganizer(connection, id, title, organizerType,
                        trimToNull(websiteUrl), order(displayOrder),
                        newPath != null ? newPath : oldPath) == 0) {
                    throw new BusinessException(404, "单位不存在");
                }
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(newPath);
            throw e;
        }
        if (newPath != null) {
            storage.delete(oldPath);
        }
    }

    public void deleteOrganizer(long id) {
        String oldPath = existingFile(connection ->
                publicContentDao.findOrganizerLogo(connection, id)).map(ContentFileRef::storedPath)
                .orElse(null);
        jdbcHelper.inTransaction(connection -> {
            if (adminContentFileDao.deleteOrganizer(connection, id) == 0) {
                throw new BusinessException(404, "单位不存在");
            }
            return null;
        });
        storage.delete(oldPath);
    }

    public List<NoticeItem> notices() {
        return jdbcHelper.withConnection(adminContentFileDao::findAllNotices);
    }

    public void createNotice(String title, String content, String publisher, Boolean urgent,
                             String validFrom, String validUntil, MultipartFile pdf) {
        String noticeTitle = requireText("通知标题", title);
        Timestamp from = parseTimestamp(validFrom, "生效时间");
        Timestamp until = parseTimestamp(validUntil, "失效时间");
        requirePeriod(from, until);
        String pdfPath = storeOptional("notices", pdf, NOTICE_EXT, NOTICE_MAX);
        String pdfName = (pdf == null || pdf.isEmpty()) ? null : sanitizeName(pdf.getOriginalFilename());
        try {
            jdbcHelper.inTransaction(connection -> {
                adminContentFileDao.insertNotice(connection, noticeTitle,
                        trimToNull(content), trimToNull(publisher),
                        Boolean.TRUE.equals(urgent), from, until, pdfName, pdfPath);
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(pdfPath);
            throw e;
        }
    }

    public void updateNotice(long id, String title, String content, String publisher,
                             Boolean urgent, String validFrom, String validUntil,
                             MultipartFile pdf) {
        String noticeTitle = requireText("通知标题", title);
        Timestamp from = parseTimestamp(validFrom, "生效时间");
        Timestamp until = parseTimestamp(validUntil, "失效时间");
        requirePeriod(from, until);

        ContentFileRef oldFile = existingFile(connection ->
                publicContentDao.findNoticePdf(connection, id)).orElse(null);
        String oldPath = oldFile == null ? null : oldFile.storedPath();
        String oldName = oldFile == null ? null : oldFile.fileName();
        String newPath = storeOptional("notices", pdf, NOTICE_EXT, NOTICE_MAX);
        String newName = (pdf == null || pdf.isEmpty()) ? null : sanitizeName(pdf.getOriginalFilename());
        try {
            jdbcHelper.inTransaction(connection -> {
                if (adminContentFileDao.updateNotice(connection, id, noticeTitle,
                        trimToNull(content), trimToNull(publisher), Boolean.TRUE.equals(urgent),
                        from, until, newPath != null ? newName : oldName,
                        newPath != null ? newPath : oldPath) == 0) {
                    throw new BusinessException(404, "通知不存在");
                }
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(newPath);
            throw e;
        }
        if (newPath != null) {
            storage.delete(oldPath);
        }
    }

    public void deleteNotice(long id) {
        String oldPath = existingFile(connection ->
                publicContentDao.findNoticePdf(connection, id)).map(ContentFileRef::storedPath)
                .orElse(null);
        jdbcHelper.inTransaction(connection -> {
            if (adminContentFileDao.deleteNotice(connection, id) == 0) {
                throw new BusinessException(404, "通知不存在");
            }
            return null;
        });
        storage.delete(oldPath);
    }

    public List<MaterialItem> materials() {
        return jdbcHelper.withConnection(publicContentDao::findMaterials);
    }

    public void createMaterial(String title, String description,
                               Integer displayOrder, MultipartFile file) {
        String materialTitle = requireText("资料标题", title);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "资料文件不能为空");
        }
        validateFile(file, MATERIAL_EXT, MATERIAL_MAX);
        String storedPath = store("materials", file);
        String fileName = sanitizeName(file.getOriginalFilename());
        try {
            jdbcHelper.inTransaction(connection -> {
                adminContentFileDao.insertMaterial(connection, materialTitle,
                        trimToNull(description), fileName, storedPath, file.getSize(),
                        order(displayOrder));
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(storedPath);
            throw e;
        }
    }

    public void updateMaterial(long id, String title, String description,
                               Integer displayOrder, MultipartFile file) {
        String materialTitle = requireText("资料标题", title);
        ContentFileRef oldFile = existingFile(connection ->
                publicContentDao.findMaterialFile(connection, id))
                .orElseThrow(() -> new BusinessException(404, "资料不存在"));
        Long oldSize = jdbcHelper.withConnection(connection ->
                adminContentFileDao.findMaterialSize(connection, id)
                        .orElseThrow(() -> new BusinessException(404, "资料不存在")));

        String newPath = null;
        String newName = null;
        long newSize = oldSize;
        if (file != null && !file.isEmpty()) {
            validateFile(file, MATERIAL_EXT, MATERIAL_MAX);
            newPath = store("materials", file);
            newName = sanitizeName(file.getOriginalFilename());
            newSize = file.getSize();
        }
        String finalPath = newPath != null ? newPath : oldFile.storedPath();
        String finalName = newName != null ? newName : oldFile.fileName();
        long finalSize = newSize;
        try {
            jdbcHelper.inTransaction(connection -> {
                if (adminContentFileDao.updateMaterial(connection, id, materialTitle,
                        trimToNull(description), finalName, finalPath, finalSize,
                        order(displayOrder)) == 0) {
                    throw new BusinessException(404, "资料不存在");
                }
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(newPath);
            throw e;
        }
        if (newPath != null) {
            storage.delete(oldFile.storedPath());
        }
    }

    public void deleteMaterial(long id) {
        String oldPath = existingFile(connection ->
                publicContentDao.findMaterialFile(connection, id)).map(ContentFileRef::storedPath)
                .orElse(null);
        jdbcHelper.inTransaction(connection -> {
            if (adminContentFileDao.deleteMaterial(connection, id) == 0) {
                throw new BusinessException(404, "资料不存在");
            }
            return null;
        });
        storage.delete(oldPath);
    }

    public List<ReportItem> reports() {
        return jdbcHelper.withConnection(publicContentDao::findReports);
    }

    public void createReport(Long topicId, Long expertId, String title, String summary,
                             String reportType, String startAt, String endAt,
                             String location, Integer displayOrder, MultipartFile ppt) {
        long expert = requirePositive(expertId, "报告专家");
        String reportTitle = requireText("报告标题", title);
        String type = normalizeReportType(reportType);
        Timestamp start = parseTimestamp(startAt, "开始时间");
        Timestamp end = parseTimestamp(endAt, "结束时间");
        requirePeriod(start, end);
        validateReportRefs(topicId, expert);

        String pptPath = storeOptional("reports", ppt, REPORT_EXT, REPORT_MAX);
        String pptName = (ppt == null || ppt.isEmpty()) ? null : sanitizeName(ppt.getOriginalFilename());
        try {
            jdbcHelper.inTransaction(connection -> {
                adminContentFileDao.insertReport(connection, topicId, expert, reportTitle,
                        trimToNull(summary), type, start, end, trimToNull(location),
                        order(displayOrder), pptName, pptPath);
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(pptPath);
            throw e;
        }
    }

    public void updateReport(long id, Long topicId, Long expertId, String title, String summary,
                             String reportType, String startAt, String endAt,
                             String location, Integer displayOrder, MultipartFile ppt) {
        long expert = requirePositive(expertId, "报告专家");
        String reportTitle = requireText("报告标题", title);
        String type = normalizeReportType(reportType);
        Timestamp start = parseTimestamp(startAt, "开始时间");
        Timestamp end = parseTimestamp(endAt, "结束时间");
        requirePeriod(start, end);
        validateReportRefs(topicId, expert);

        ContentFileRef oldFile = existingFile(connection ->
                publicContentDao.findReportPpt(connection, id)).orElse(null);
        String oldPath = oldFile == null ? null : oldFile.storedPath();
        String oldName = oldFile == null ? null : oldFile.fileName();
        String newPath = storeOptional("reports", ppt, REPORT_EXT, REPORT_MAX);
        String newName = (ppt == null || ppt.isEmpty()) ? null : sanitizeName(ppt.getOriginalFilename());
        try {
            jdbcHelper.inTransaction(connection -> {
                if (adminContentFileDao.updateReport(connection, id, topicId, expert,
                        reportTitle, trimToNull(summary), type, start, end,
                        trimToNull(location), order(displayOrder),
                        newPath != null ? newName : oldName,
                        newPath != null ? newPath : oldPath) == 0) {
                    throw new BusinessException(404, "报告不存在");
                }
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(newPath);
            throw e;
        }
        if (newPath != null) {
            storage.delete(oldPath);
        }
    }

    public void deleteReport(long id) {
        String oldPath = existingFile(connection ->
                publicContentDao.findReportPpt(connection, id)).map(ContentFileRef::storedPath)
                .orElse(null);
        jdbcHelper.inTransaction(connection -> {
            if (adminContentFileDao.deleteReport(connection, id) == 0) {
                throw new BusinessException(404, "报告不存在");
            }
            return null;
        });
        storage.delete(oldPath);
    }

    public List<ExpertItem> experts() {
        return jdbcHelper.withConnection(connection ->
                publicContentDao.findExperts(connection, null));
    }

    public void createExpert(String expertType, String name, String gender,
                             String workUnit, String address, String postalCode,
                             String personalWebsite, String bio,
                             Integer displayOrder, MultipartFile photo) {
        String type = requireEnum("专家类型", expertType, EXPERT_TYPES);
        String expertName = requireText("专家姓名", name);
        String normalizedGender = normalizeGender(gender);
        String photoPath = storeOptional("experts", photo, EXPERT_EXT, EXPERT_MAX);
        try {
            jdbcHelper.inTransaction(connection -> {
                adminContentFileDao.insertExpert(connection, type, expertName,
                        normalizedGender, trimToNull(workUnit), trimToNull(address),
                        trimToNull(postalCode), trimToNull(personalWebsite),
                        trimToNull(bio), photoPath, order(displayOrder));
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(photoPath);
            throw e;
        }
    }

    public void updateExpert(long id, String expertType, String name, String gender,
                             String workUnit, String address, String postalCode,
                             String personalWebsite, String bio,
                             Integer displayOrder, MultipartFile photo) {
        String type = requireEnum("专家类型", expertType, EXPERT_TYPES);
        String expertName = requireText("专家姓名", name);
        String normalizedGender = normalizeGender(gender);
        String oldPath = existingFile(connection ->
                publicContentDao.findExpertPhoto(connection, id)).map(ContentFileRef::storedPath)
                .orElse(null);
        String newPath = storeOptional("experts", photo, EXPERT_EXT, EXPERT_MAX);
        try {
            jdbcHelper.inTransaction(connection -> {
                if (adminContentFileDao.updateExpert(connection, id, type, expertName,
                        normalizedGender, trimToNull(workUnit), trimToNull(address),
                        trimToNull(postalCode), trimToNull(personalWebsite), trimToNull(bio),
                        newPath != null ? newPath : oldPath, order(displayOrder)) == 0) {
                    throw new BusinessException(404, "专家不存在");
                }
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(newPath);
            throw e;
        }
        if (newPath != null) {
            storage.delete(oldPath);
        }
    }

    public void deleteExpert(long id) {
        String oldPath = existingFile(connection ->
                publicContentDao.findExpertPhoto(connection, id)).map(ContentFileRef::storedPath)
                .orElse(null);
        jdbcHelper.inTransaction(connection -> {
            if (adminContentFileDao.countReportsByExpert(connection, id) > 0) {
                throw new BusinessException(409, "专家已被报告引用，不能删除");
            }
            if (adminContentFileDao.deleteExpert(connection, id) == 0) {
                throw new BusinessException(404, "专家不存在");
            }
            return null;
        });
        storage.delete(oldPath);
    }

    private void validateReportRefs(Long topicId, long expertId) {
        jdbcHelper.withConnection(connection -> {
            boolean expertExists = publicContentDao.findExperts(connection, null).stream()
                    .anyMatch(item -> item.id() == expertId);
            if (!expertExists) {
                throw new BusinessException(400, "报告专家不存在");
            }
            if (topicId != null) {
                boolean topicExists = publicContentDao.findTopics(connection).stream()
                        .anyMatch(item -> item.id() == topicId);
                if (!topicExists) {
                    throw new BusinessException(400, "专题不存在");
                }
            }
            return null;
        });
    }

    private String storeOptional(String category, MultipartFile file,
                                 Set<String> extensions, long maxSize) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        validateFile(file, extensions, maxSize);
        return store(category, file);
    }

    private String store(String category, MultipartFile file) {
        String extension = extensionOf(sanitizeName(file.getOriginalFilename()));
        try {
            return storage.store(category, file, extension);
        } catch (IOException e) {
            throw new BusinessException(500, "保存文件失败");
        }
    }

    private void validateFile(MultipartFile file, Set<String> extensions, long maxSize) {
        if (file.getSize() > maxSize) {
            throw new BusinessException(400, "文件超过大小限制");
        }
        String extension = extensionOf(sanitizeName(file.getOriginalFilename()));
        if (!extensions.contains(extension)) {
            throw new BusinessException(400, "不支持的文件类型: " + extension);
        }
    }

    private Optional<ContentFileRef> existingFile(FileLookup lookup) {
        return jdbcHelper.withConnection(lookup::find);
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

    private void requirePeriod(Timestamp start, Timestamp end) {
        if (start != null && end != null && end.before(start)) {
            throw new BusinessException(400, "结束时间不能早于开始时间");
        }
    }

    private String normalizeGender(String value) {
        String gender = trimToNull(value);
        if (gender == null) {
            return null;
        }
        String normalized = gender.toUpperCase(Locale.ROOT);
        if (!GENDERS.contains(normalized)) {
            throw new BusinessException(400, "性别取值不合法");
        }
        return normalized;
    }

    private String normalizeReportType(String value) {
        String type = value == null || value.isBlank()
                ? "KEYNOTE" : value.trim().toUpperCase(Locale.ROOT);
        if (!REPORT_TYPES.contains(type)) {
            throw new BusinessException(400, "报告类型不合法");
        }
        return type;
    }

    private String requireEnum(String label, String value, Set<String> allowed) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(400, label + "不能为空");
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!allowed.contains(normalized)) {
            throw new BusinessException(400, label + "取值不合法");
        }
        return normalized;
    }

    private String requireText(String label, String value) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw new BusinessException(400, label + "不能为空");
        }
        return trimmed;
    }

    private long requirePositive(Long value, String label) {
        if (value == null || value <= 0) {
            throw new BusinessException(400, label + "不能为空");
        }
        return value;
    }

    private int order(Integer value) {
        return value == null ? 0 : value;
    }

    private String sanitizeName(String originalName) {
        String name = originalName == null ? "" : originalName.trim().replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.isBlank()) {
            name = "file";
        }
        if (name.length() > 255) {
            name = name.substring(name.length() - 255);
        }
        return name;
    }

    private String extensionOf(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @FunctionalInterface
    private interface FileLookup {
        Optional<ContentFileRef> find(java.sql.Connection connection) throws java.sql.SQLException;
    }
}
