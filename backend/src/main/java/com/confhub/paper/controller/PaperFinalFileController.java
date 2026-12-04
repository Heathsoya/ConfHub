package com.confhub.paper.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.AuthContext;
import com.confhub.paper.dto.PaperFinalFileResponse;
import com.confhub.paper.service.PaperFinalFileService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/papers/{paperId}/final-file")
public class PaperFinalFileController {

    private final PaperFinalFileService paperFinalFileService;

    public PaperFinalFileController(PaperFinalFileService paperFinalFileService) {
        this.paperFinalFileService = paperFinalFileService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<PaperFinalFileResponse>> upload(
            HttpServletRequest request,
            @PathVariable long paperId,
            @RequestPart("file") MultipartFile file) {
        PaperFinalFileResponse response = paperFinalFileService.upload(
                AuthContext.requireUserId(request), paperId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response));
    }

    @GetMapping
    public ResponseEntity<Resource> download(HttpServletRequest request,
                                             @PathVariable long paperId) {
        PaperFinalFileService.Download download = paperFinalFileService.downloadForAuthor(
                AuthContext.requireUserId(request), paperId);
        return response(download);
    }

    public static ResponseEntity<Resource> response(PaperFinalFileService.Download download) {
        ContentDisposition disposition = ContentDisposition.builder("attachment")
                .filename(download.getFileName(), StandardCharsets.UTF_8)
                .build();
        MediaType mediaType = MediaTypeFactory.getMediaType(download.getFileName())
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(download.getResource());
    }
}
