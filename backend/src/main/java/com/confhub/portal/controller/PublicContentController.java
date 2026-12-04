package com.confhub.portal.controller;

import com.confhub.common.api.ApiResponse;
import com.confhub.portal.dto.CfpResponse;
import com.confhub.portal.dto.ExpertItem;
import com.confhub.portal.dto.HomeResponse;
import com.confhub.portal.dto.MaterialItem;
import com.confhub.portal.dto.NoticeItem;
import com.confhub.portal.dto.RegistrationRequest;
import com.confhub.portal.dto.RegistrationResponse;
import com.confhub.portal.dto.ReportItem;
import com.confhub.portal.dto.ScheduleItem;
import com.confhub.portal.service.PublicContentService;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/public")
public class PublicContentController {

    private final PublicContentService publicContentService;

    public PublicContentController(PublicContentService publicContentService) {
        this.publicContentService = publicContentService;
    }

    @GetMapping("/home")
    public ApiResponse<HomeResponse> home() {
        return ApiResponse.ok(publicContentService.home());
    }

    @GetMapping("/cfp")
    public ApiResponse<CfpResponse> cfp() {
        return ApiResponse.ok(publicContentService.cfp());
    }

    @GetMapping("/experts")
    public ApiResponse<List<ExpertItem>> experts(@RequestParam(required = false) String type) {
        return ApiResponse.ok(publicContentService.experts(type));
    }

    @GetMapping("/reports")
    public ApiResponse<List<ReportItem>> reports() {
        return ApiResponse.ok(publicContentService.reports());
    }

    @GetMapping("/schedule")
    public ApiResponse<List<ScheduleItem>> schedule() {
        return ApiResponse.ok(publicContentService.schedule());
    }

    @GetMapping("/notices")
    public ApiResponse<List<NoticeItem>> notices() {
        return ApiResponse.ok(publicContentService.notices());
    }

    @GetMapping("/materials")
    public ApiResponse<List<MaterialItem>> materials() {
        return ApiResponse.ok(publicContentService.materials());
    }

    @PostMapping("/registrations")
    public ResponseEntity<ApiResponse<RegistrationResponse>> register(
            @Valid @RequestBody RegistrationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(publicContentService.register(request)));
    }

    @GetMapping("/materials/{id}/file")
    public ResponseEntity<Resource> materialFile(@PathVariable long id) {
        return fileResponse(publicContentService.materialFile(id), false);
    }

    @GetMapping("/notices/{id}/pdf")
    public ResponseEntity<Resource> noticePdf(@PathVariable long id) {
        return fileResponse(publicContentService.noticePdf(id), false);
    }

    @GetMapping("/reports/{id}/ppt")
    public ResponseEntity<Resource> reportPpt(@PathVariable long id) {
        return fileResponse(publicContentService.reportPpt(id), false);
    }

    @GetMapping("/experts/{id}/photo")
    public ResponseEntity<Resource> expertPhoto(@PathVariable long id) {
        return fileResponse(publicContentService.expertPhoto(id), true);
    }

    @GetMapping("/organizers/{id}/logo")
    public ResponseEntity<Resource> organizerLogo(@PathVariable long id) {
        return fileResponse(publicContentService.organizerLogo(id), true);
    }

    private ResponseEntity<Resource> fileResponse(PublicContentService.PublicFile file,
                                                  boolean inline) {
        String fileName = baseName(file.fileName());
        ContentDisposition disposition = ContentDisposition
                .builder(inline ? "inline" : "attachment")
                .filename(fileName, StandardCharsets.UTF_8)
                .build();
        MediaType mediaType = MediaTypeFactory.getMediaType(fileName)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .body(file.resource());
    }

    private String baseName(String value) {
        String name = value == null ? "" : value.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        return slash >= 0 ? name.substring(slash + 1) : name;
    }
}
