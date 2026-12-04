package com.confhub.paper.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.paper.dto.PaperDetailResponse;
import com.confhub.paper.model.PaperFile;
import com.confhub.paper.service.PaperFileService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@RestController
@RequestMapping("/api/papers/{paperId}/files")
public class PaperFileController {

    private final PaperFileService paperFileService;

    public PaperFileController(PaperFileService paperFileService) {
        this.paperFileService = paperFileService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PaperDetailResponse.File>> upload(
            HttpServletRequest request,
            @PathVariable long paperId,
            @RequestParam(value = "fileType", defaultValue = "SUPPLEMENT") String fileType,
            @RequestPart("file") MultipartFile file) {
        PaperDetailResponse.File uploaded = paperFileService.upload(
                AuthContext.requireUserId(request), paperId, fileType, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(uploaded));
    }

    @GetMapping("/{fileId}")
    public ResponseEntity<Resource> download(
            HttpServletRequest request,
            @PathVariable long paperId,
            @PathVariable long fileId,
            @RequestParam(defaultValue = "false") boolean download) {
        PaperFileService.Download result = paperFileService.download(
                AuthContext.requireUserId(request), paperId, fileId);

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

    @DeleteMapping("/{fileId}")
    public ResponseEntity<Void> delete(
            HttpServletRequest request,
            @PathVariable long paperId,
            @PathVariable long fileId) {
        paperFileService.delete(AuthContext.requireUserId(request), paperId, fileId);
        return ResponseEntity.noContent().build();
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
