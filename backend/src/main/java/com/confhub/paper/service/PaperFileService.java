package com.confhub.paper.service;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.paper.dao.PaperDao;
import com.confhub.paper.dao.PaperFileDao;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.model.Paper;
import com.confhub.paper.model.PaperFile;
import com.confhub.paper.storage.PaperFileStorage;
import com.confhub.review.dao.ReviewAssignmentDao;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Locale;
import java.util.Set;

@Service
public class PaperFileService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;
    private static final String TYPE_MAIN = "MAIN";
    private static final String TYPE_SUPPLEMENT = "SUPPLEMENT";
    private static final Set<String> MAIN_EXTENSIONS = Set.of("pdf", "doc", "docx");
    private static final Set<String> SUPPLEMENT_EXTENSIONS =
            Set.of("pdf", "doc", "docx", "jpg", "jpeg", "png");

    private final JdbcHelper jdbcHelper;
    private final PaperDao paperDao;
    private final PaperFileDao paperFileDao;
    private final PaperFileStorage storage;
    private final ReviewAssignmentDao reviewAssignmentDao;

    public PaperFileService(JdbcHelper jdbcHelper,
                            PaperDao paperDao,
                            PaperFileDao paperFileDao,
                            PaperFileStorage storage,
                            ReviewAssignmentDao reviewAssignmentDao) {
        this.jdbcHelper = jdbcHelper;
        this.paperDao = paperDao;
        this.paperFileDao = paperFileDao;
        this.storage = storage;
        this.reviewAssignmentDao = reviewAssignmentDao;
    }

    public PaperDetailResponse.File upload(long userId,
                                           long paperId,
                                           String fileType,
                                           MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "文件不能为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(400, "单个文件不能超过 10MB");
        }

        String type = normalizeFileType(fileType);
        String originalName = sanitizeName(file.getOriginalFilename());
        String extension = extensionOf(originalName);
        Set<String> allowed = TYPE_MAIN.equals(type) ? MAIN_EXTENSIONS : SUPPLEMENT_EXTENSIONS;
        if (!allowed.contains(extension)) {
            throw new BusinessException(400, "不支持的文件类型: " + extension);
        }

        PaperFile oldMain = jdbcHelper.withConnection(connection -> {
            Paper paper = paperDao.findByIdAndSubmitter(connection, paperId, userId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            requireEditable(paper);
            return TYPE_MAIN.equals(type)
                    ? paperFileDao.findMainByPaper(connection, paperId).orElse(null)
                    : null;
        });

        String storedPath;
        try {
            storedPath = storage.store(paperId, file, extension);
        } catch (IOException e) {
            throw new BusinessException(500, "保存文件失败");
        }

        String mimeType = file.getContentType() == null ? "application/octet-stream" : file.getContentType();
        PaperFile saved;
        try {
            saved = jdbcHelper.inTransaction(connection -> {
                Paper paper = paperDao.findByIdAndSubmitter(connection, paperId, userId)
                        .orElseThrow(() -> new BusinessException(404, "论文不存在"));
                requireEditable(paper);

                if (TYPE_MAIN.equals(type)) {
                    paperFileDao.deleteMainByPaper(connection, paperId);
                }

                PaperFile model = new PaperFile();
                model.setPaperId(paperId);
                model.setFileType(type);
                model.setOriginalName(originalName);
                model.setStoredPath(storedPath);
                model.setMimeType(mimeType);
                model.setSizeBytes(file.getSize());
                model.setId(paperFileDao.insert(connection, model));
                return model;
            });
        } catch (RuntimeException e) {
            storage.delete(storedPath);
            throw e;
        }

        if (oldMain != null) {
            storage.delete(oldMain.getStoredPath());
        }
        return toResponse(saved);
    }

    public Download download(long userId, long paperId, long fileId) {
        return jdbcHelper.withConnection(connection -> {
            // 作者本人或被分配的评审专家可以下载；其他情况统一 404
            boolean owner = paperDao.findByIdAndSubmitter(connection, paperId, userId).isPresent();
            if (!owner && !reviewAssignmentDao.existsForReviewer(connection, paperId, userId)) {
                throw new BusinessException(404, "论文不存在");
            }
            return loadDownload(connection, paperId, fileId);
        });
    }

    /**
     * 管理员下载任意论文文件；权限由 Controller 的 @RequireRole("ADMIN") 保证。
     */
    public Download downloadForAdmin(long paperId, long fileId) {
        return jdbcHelper.withConnection(connection ->
                loadDownload(connection, paperId, fileId));
    }

    private Download loadDownload(Connection connection, long paperId, long fileId)
            throws SQLException {
        PaperFile file = paperFileDao.findByIdAndPaper(connection, fileId, paperId)
                .orElseThrow(() -> new BusinessException(404, "文件不存在"));
        try {
            Resource resource = storage.load(file.getStoredPath());
            return new Download(file, resource);
        } catch (IOException e) {
            throw new BusinessException(404, "文件不存在");
        }
    }

    public void delete(long userId, long paperId, long fileId) {
        PaperFile file = jdbcHelper.withConnection(connection -> {
            Paper paper = paperDao.findByIdAndSubmitter(connection, paperId, userId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            requireEditable(paper);
            return paperFileDao.findByIdAndPaper(connection, fileId, paperId)
                    .orElseThrow(() -> new BusinessException(404, "文件不存在"));
        });

        jdbcHelper.inTransaction(connection -> {
            Paper paper = paperDao.findByIdAndSubmitter(connection, paperId, userId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            requireEditable(paper);
            if (paperFileDao.deleteById(connection, fileId, paperId) == 0) {
                throw new BusinessException(404, "文件不存在");
            }
            return null;
        });

        storage.delete(file.getStoredPath());
    }

    public void deletePaperDirectory(long paperId) {
        storage.deletePaperDirectory(paperId);
    }

    private String normalizeFileType(String fileType) {
        if (fileType == null || fileType.isBlank()) {
            throw new BusinessException(400, "文件类型不能为空");
        }
        String type = fileType.trim().toUpperCase(Locale.ROOT);
        if (!TYPE_MAIN.equals(type) && !TYPE_SUPPLEMENT.equals(type)) {
            throw new BusinessException(400, "文件类型只能是 MAIN 或 SUPPLEMENT");
        }
        return type;
    }

    /**
     * 草稿和“待提交修改稿”阶段允许增删/替换文件；
     * 其他状态（送审中、意见已返回、已决定）只读。
     */
    private void requireEditable(Paper paper) {
        String status = paper.getStatus();
        if (!"DRAFT".equals(status) && !"REVISION_REQUESTED".equals(status)) {
            throw new BusinessException(409, "只有草稿或待提交修改稿可以修改文件");
        }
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

    private String extensionOf(String originalName) {
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return "";
        }
        return originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private PaperDetailResponse.File toResponse(PaperFile file) {
        PaperDetailResponse.File response = new PaperDetailResponse.File();
        response.setId(file.getId());
        response.setFileType(file.getFileType());
        response.setOriginalName(file.getOriginalName());
        response.setMimeType(file.getMimeType());
        response.setSizeBytes(file.getSizeBytes());
        response.setUploadedAt(file.getUploadedAt());
        return response;
    }

    public static class Download {
        private final PaperFile file;
        private final Resource resource;

        public Download(PaperFile file, Resource resource) {
            this.file = file;
            this.resource = resource;
        }

        public PaperFile getFile() {
            return file;
        }

        public Resource getResource() {
            return resource;
        }
    }
}
