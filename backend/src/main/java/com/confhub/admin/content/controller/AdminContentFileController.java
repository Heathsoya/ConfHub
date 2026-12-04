package com.confhub.admin.content.controller;

import com.confhub.admin.content.service.AdminContentFileService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.RequireRole;
import com.confhub.portal.dto.ExpertItem;
import com.confhub.portal.dto.MaterialItem;
import com.confhub.portal.dto.NoticeItem;
import com.confhub.portal.dto.OrganizerItem;
import com.confhub.portal.dto.ReportItem;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/admin/content")
@RequireRole("ADMIN")
public class AdminContentFileController {

    private final AdminContentFileService adminContentFileService;

    public AdminContentFileController(AdminContentFileService adminContentFileService) {
        this.adminContentFileService = adminContentFileService;
    }

    @GetMapping("/organizers")
    public ApiResponse<List<OrganizerItem>> organizers() {
        return ApiResponse.ok(adminContentFileService.organizers());
    }

    @PostMapping(value = "/organizers", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> createOrganizer(
            @RequestParam String name,
            @RequestParam String organizerType,
            @RequestParam(required = false) String websiteUrl,
            @RequestParam(required = false) Integer displayOrder,
            @RequestPart(value = "file", required = false) MultipartFile logo) {
        adminContentFileService.createOrganizer(name, organizerType, websiteUrl, displayOrder, logo);
        return ApiResponse.ok();
    }

    @PutMapping(value = "/organizers/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> updateOrganizer(
            @PathVariable long id,
            @RequestParam String name,
            @RequestParam String organizerType,
            @RequestParam(required = false) String websiteUrl,
            @RequestParam(required = false) Integer displayOrder,
            @RequestPart(value = "file", required = false) MultipartFile logo) {
        adminContentFileService.updateOrganizer(
                id, name, organizerType, websiteUrl, displayOrder, logo);
        return ApiResponse.ok();
    }

    @DeleteMapping("/organizers/{id}")
    public ApiResponse<Void> deleteOrganizer(@PathVariable long id) {
        adminContentFileService.deleteOrganizer(id);
        return ApiResponse.ok();
    }

    @GetMapping("/notices")
    public ApiResponse<List<NoticeItem>> notices() {
        return ApiResponse.ok(adminContentFileService.notices());
    }

    @PostMapping(value = "/notices", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> createNotice(
            @RequestParam String title,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) String publisher,
            @RequestParam(required = false) Boolean isUrgent,
            @RequestParam(required = false) String validFrom,
            @RequestParam(required = false) String validUntil,
            @RequestPart(value = "file", required = false) MultipartFile pdf) {
        adminContentFileService.createNotice(
                title, content, publisher, isUrgent, validFrom, validUntil, pdf);
        return ApiResponse.ok();
    }

    @PutMapping(value = "/notices/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> updateNotice(
            @PathVariable long id,
            @RequestParam String title,
            @RequestParam(required = false) String content,
            @RequestParam(required = false) String publisher,
            @RequestParam(required = false) Boolean isUrgent,
            @RequestParam(required = false) String validFrom,
            @RequestParam(required = false) String validUntil,
            @RequestPart(value = "file", required = false) MultipartFile pdf) {
        adminContentFileService.updateNotice(
                id, title, content, publisher, isUrgent, validFrom, validUntil, pdf);
        return ApiResponse.ok();
    }

    @DeleteMapping("/notices/{id}")
    public ApiResponse<Void> deleteNotice(@PathVariable long id) {
        adminContentFileService.deleteNotice(id);
        return ApiResponse.ok();
    }

    @GetMapping("/materials")
    public ApiResponse<List<MaterialItem>> materials() {
        return ApiResponse.ok(adminContentFileService.materials());
    }

    @PostMapping(value = "/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> createMaterial(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Integer displayOrder,
            @RequestPart("file") MultipartFile file) {
        adminContentFileService.createMaterial(title, description, displayOrder, file);
        return ApiResponse.ok();
    }

    @PutMapping(value = "/materials/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> updateMaterial(
            @PathVariable long id,
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) Integer displayOrder,
            @RequestPart(value = "file", required = false) MultipartFile file) {
        adminContentFileService.updateMaterial(id, title, description, displayOrder, file);
        return ApiResponse.ok();
    }

    @DeleteMapping("/materials/{id}")
    public ApiResponse<Void> deleteMaterial(@PathVariable long id) {
        adminContentFileService.deleteMaterial(id);
        return ApiResponse.ok();
    }

    @GetMapping("/reports")
    public ApiResponse<List<ReportItem>> reports() {
        return ApiResponse.ok(adminContentFileService.reports());
    }

    @PostMapping(value = "/reports", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> createReport(
            @RequestParam(required = false) Long topicId,
            @RequestParam Long expertId,
            @RequestParam String title,
            @RequestParam(required = false) String summary,
            @RequestParam(required = false) String reportType,
            @RequestParam(required = false) String startAt,
            @RequestParam(required = false) String endAt,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Integer displayOrder,
            @RequestPart(value = "file", required = false) MultipartFile ppt) {
        adminContentFileService.createReport(topicId, expertId, title, summary, reportType,
                startAt, endAt, location, displayOrder, ppt);
        return ApiResponse.ok();
    }

    @PutMapping(value = "/reports/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> updateReport(
            @PathVariable long id,
            @RequestParam(required = false) Long topicId,
            @RequestParam Long expertId,
            @RequestParam String title,
            @RequestParam(required = false) String summary,
            @RequestParam(required = false) String reportType,
            @RequestParam(required = false) String startAt,
            @RequestParam(required = false) String endAt,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) Integer displayOrder,
            @RequestPart(value = "file", required = false) MultipartFile ppt) {
        adminContentFileService.updateReport(id, topicId, expertId, title, summary, reportType,
                startAt, endAt, location, displayOrder, ppt);
        return ApiResponse.ok();
    }

    @DeleteMapping("/reports/{id}")
    public ApiResponse<Void> deleteReport(@PathVariable long id) {
        adminContentFileService.deleteReport(id);
        return ApiResponse.ok();
    }

    @GetMapping("/experts")
    public ApiResponse<List<ExpertItem>> experts() {
        return ApiResponse.ok(adminContentFileService.experts());
    }

    @PostMapping(value = "/experts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> createExpert(
            @RequestParam String expertType,
            @RequestParam String name,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String workUnit,
            @RequestParam(required = false) String address,
            @RequestParam(required = false) String postalCode,
            @RequestParam(required = false) String personalWebsite,
            @RequestParam(required = false) String bio,
            @RequestParam(required = false) Integer displayOrder,
            @RequestPart(value = "file", required = false) MultipartFile photo) {
        adminContentFileService.createExpert(expertType, name, gender, workUnit, address,
                postalCode, personalWebsite, bio, displayOrder, photo);
        return ApiResponse.ok();
    }

    @PutMapping(value = "/experts/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<Void> updateExpert(
            @PathVariable long id,
            @RequestParam String expertType,
            @RequestParam String name,
            @RequestParam(required = false) String gender,
            @RequestParam(required = false) String workUnit,
            @RequestParam(required = false) String address,
            @RequestParam(required = false) String postalCode,
            @RequestParam(required = false) String personalWebsite,
            @RequestParam(required = false) String bio,
            @RequestParam(required = false) Integer displayOrder,
            @RequestPart(value = "file", required = false) MultipartFile photo) {
        adminContentFileService.updateExpert(id, expertType, name, gender, workUnit, address,
                postalCode, personalWebsite, bio, displayOrder, photo);
        return ApiResponse.ok();
    }

    @DeleteMapping("/experts/{id}")
    public ApiResponse<Void> deleteExpert(@PathVariable long id) {
        adminContentFileService.deleteExpert(id);
        return ApiResponse.ok();
    }
}
