package com.confhub.admin.paper.controller;

import com.confhub.common.security.RequireRole;
import com.confhub.paper.model.PaperFile;
import com.confhub.paper.service.PaperFileService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@RestController
@RequestMapping("/api/admin/papers/{paperId}/files")
@RequireRole("ADMIN")
public class AdminPaperFileController {

    private final PaperFileService paperFileService;

    public AdminPaperFileController(PaperFileService paperFileService) {
        this.paperFileService = paperFileService;
    }

    @GetMapping("/{fileId}")
    public ResponseEntity<Resource> download(@PathVariable long paperId,
                                             @PathVariable long fileId,
                                             @RequestParam(defaultValue = "false") boolean download) {
        PaperFileService.Download result = paperFileService.downloadForAdmin(paperId, fileId);
        PaperFile file = result.getFile();
        boolean inline = !download && isPreviewable(file.getOriginalName());
        ContentDisposition disposition = ContentDisposition.builder(inline ? "inline" : "attachment")
                .filename(file.getOriginalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(resolveMediaType(file.getMimeType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(result.getResource());
    }

    private MediaType resolveMediaType(String mimeType) {
        if (mimeType == null || mimeType.isBlank()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        try {
            return MediaType.parseMediaType(mimeType);
        } catch (IllegalArgumentException e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private boolean isPreviewable(String originalName) {
        String name = originalName == null ? "" : originalName.toLowerCase(Locale.ROOT);
        return name.endsWith(".pdf") || name.endsWith(".jpg") || name.endsWith(".jpeg")
                || name.endsWith(".png");
    }
}
