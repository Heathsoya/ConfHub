package com.confhub.paper.service;

import com.confhub.common.db.JdbcHelper;
import com.confhub.common.exception.BusinessException;
import com.confhub.paper.dao.PaperDao;
import com.confhub.paper.dao.PaperStatusHistoryDao;
import com.confhub.paper.dto.PaperFinalFileResponse;
import com.confhub.paper.model.Paper;
import com.confhub.paper.storage.PaperFileStorage;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Locale;
import java.util.Set;

@Service
public class PaperFinalFileService {

    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "doc", "docx");
    private static final String STATUS_ACCEPTED = "ACCEPTED";
    private static final String STATUS_FINAL_SUBMITTED = "FINAL_SUBMITTED";

    private final JdbcHelper jdbcHelper;
    private final PaperDao paperDao;
    private final PaperStatusHistoryDao paperStatusHistoryDao;
    private final PaperFileStorage storage;

    public PaperFinalFileService(JdbcHelper jdbcHelper,
                                 PaperDao paperDao,
                                 PaperStatusHistoryDao paperStatusHistoryDao,
                                 PaperFileStorage storage) {
        this.jdbcHelper = jdbcHelper;
        this.paperDao = paperDao;
        this.paperStatusHistoryDao = paperStatusHistoryDao;
        this.storage = storage;
    }

    public PaperFinalFileResponse upload(long userId, long paperId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(400, "单个文件不能超过 10MB");
        }

        String originalName = sanitizeName(file.getOriginalFilename());
        String extension = extensionOf(originalName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(400, "定稿只支持 pdf/doc/docx");
        }

        Paper paper = jdbcHelper.withConnection(connection ->
                paperDao.findById(connection, paperId)
                        .orElseThrow(() -> new BusinessException(404, "论文不存在")));
        if (paper.getSubmitterId() != userId) {
            throw new BusinessException(404, "论文不存在");
        }
        if (!STATUS_ACCEPTED.equals(paper.getStatus())) {
            throw new BusinessException(409, "只有已录用论文可以上传定稿");
        }
        String oldPath = paper.getFinalFilePath();

        String storedPath;
        try {
            storedPath = storage.store(paperId, file, extension);
        } catch (IOException e) {
            throw new BusinessException(500, "保存定稿失败");
        }

        try {
            jdbcHelper.inTransaction(connection -> {
                Paper current = paperDao.findById(connection, paperId)
                        .orElseThrow(() -> new BusinessException(404, "论文不存在"));
                if (current.getSubmitterId() != userId
                        || !STATUS_ACCEPTED.equals(current.getStatus())) {
                    throw new BusinessException(409, "论文状态已变化");
                }
                if (paperDao.updateFinalFile(
                        connection, paperId, userId, originalName, storedPath) == 0) {
                    throw new BusinessException(409, "论文状态已变化");
                }
                paperStatusHistoryDao.insert(
                        connection, paperId, STATUS_ACCEPTED, STATUS_FINAL_SUBMITTED,
                        userId, "作者提交定稿");
                return null;
            });
        } catch (RuntimeException e) {
            storage.delete(storedPath);
            throw e;
        }

        if (oldPath != null && !oldPath.equals(storedPath)) {
            storage.delete(oldPath);
        }

        Paper updated = jdbcHelper.withConnection(connection ->
                paperDao.findById(connection, paperId)
                        .orElseThrow(() -> new BusinessException(404, "论文不存在")));
        return new PaperFinalFileResponse(updated.getFinalFileName(), updated.getFinalSubmittedAt());
    }

    public Download downloadForAuthor(long userId, long paperId) {
        return jdbcHelper.withConnection(connection -> {
            Paper paper = paperDao.findById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            if (paper.getSubmitterId() != userId) {
                throw new BusinessException(404, "论文不存在");
            }
            return load(paper);
        });
    }

    public Download downloadForAdmin(long paperId) {
        return jdbcHelper.withConnection(connection -> {
            Paper paper = paperDao.findById(connection, paperId)
                    .orElseThrow(() -> new BusinessException(404, "论文不存在"));
            return load(paper);
        });
    }

    private Download load(Paper paper) {
        if (paper.getFinalFilePath() == null || paper.getFinalFilePath().isBlank()) {
            throw new BusinessException(404, "定稿不存在");
        }
        try {
            Resource resource = storage.load(paper.getFinalFilePath());
            return new Download(paper.getFinalFileName(), resource);
        } catch (IOException e) {
            throw new BusinessException(404, "定稿不存在");
        }
    }

    private String sanitizeName(String originalName) {
        String name = originalName == null ? "" : originalName.trim().replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        if (name.isBlank()) {
            name = "final.pdf";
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

    public static class Download {

        private final String fileName;
        private final Resource resource;

        public Download(String fileName, Resource resource) {
            this.fileName = fileName;
            this.resource = resource;
        }

        public String getFileName() {
            return fileName;
        }

        public Resource getResource() {
            return resource;
        }
    }
}
