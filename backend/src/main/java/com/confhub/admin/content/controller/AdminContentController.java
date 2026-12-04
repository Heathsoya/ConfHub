package com.confhub.admin.content.controller;

import com.confhub.admin.content.dto.ConferenceUpdateRequest;
import com.confhub.admin.content.dto.DateRequest;
import com.confhub.admin.content.dto.ScheduleRequest;
import com.confhub.admin.content.dto.TopicRequest;
import com.confhub.admin.content.service.AdminContentService;
import com.confhub.common.api.ApiResponse;
import com.confhub.common.security.RequireRole;
import com.confhub.portal.dto.ConferenceInfoResponse;
import com.confhub.portal.dto.ImportantDateItem;
import com.confhub.portal.dto.ScheduleItem;
import com.confhub.portal.dto.TopicItem;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/content")
@RequireRole("ADMIN")
public class AdminContentController {

    private final AdminContentService adminContentService;

    public AdminContentController(AdminContentService adminContentService) {
        this.adminContentService = adminContentService;
    }

    @GetMapping("/conference")
    public ApiResponse<ConferenceInfoResponse> conference() {
        return ApiResponse.ok(adminContentService.getConference());
    }

    @PutMapping("/conference")
    public ApiResponse<ConferenceInfoResponse> updateConference(
            @Valid @RequestBody ConferenceUpdateRequest body) {
        return ApiResponse.ok(adminContentService.updateConference(body));
    }

    @GetMapping("/dates")
    public ApiResponse<List<ImportantDateItem>> dates() {
        return ApiResponse.ok(adminContentService.listDates());
    }

    @PostMapping("/dates")
    public ApiResponse<Void> createDate(@Valid @RequestBody DateRequest body) {
        adminContentService.createDate(body);
        return ApiResponse.ok();
    }

    @PutMapping("/dates/{id}")
    public ApiResponse<Void> updateDate(@PathVariable long id,
                                        @Valid @RequestBody DateRequest body) {
        adminContentService.updateDate(id, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/dates/{id}")
    public ApiResponse<Void> deleteDate(@PathVariable long id) {
        adminContentService.deleteDate(id);
        return ApiResponse.ok();
    }

    @GetMapping("/topics")
    public ApiResponse<List<TopicItem>> topics() {
        return ApiResponse.ok(adminContentService.listTopics());
    }

    @PostMapping("/topics")
    public ApiResponse<Void> createTopic(@Valid @RequestBody TopicRequest body) {
        adminContentService.createTopic(body);
        return ApiResponse.ok();
    }

    @PutMapping("/topics/{id}")
    public ApiResponse<Void> updateTopic(@PathVariable long id,
                                         @Valid @RequestBody TopicRequest body) {
        adminContentService.updateTopic(id, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/topics/{id}")
    public ApiResponse<Void> deleteTopic(@PathVariable long id) {
        adminContentService.deleteTopic(id);
        return ApiResponse.ok();
    }

    @GetMapping("/schedule")
    public ApiResponse<List<ScheduleItem>> schedule() {
        return ApiResponse.ok(adminContentService.listSchedule());
    }

    @PostMapping("/schedule")
    public ApiResponse<Void> createSchedule(@Valid @RequestBody ScheduleRequest body) {
        adminContentService.createSchedule(body);
        return ApiResponse.ok();
    }

    @PutMapping("/schedule/{id}")
    public ApiResponse<Void> updateSchedule(@PathVariable long id,
                                            @Valid @RequestBody ScheduleRequest body) {
        adminContentService.updateSchedule(id, body);
        return ApiResponse.ok();
    }

    @DeleteMapping("/schedule/{id}")
    public ApiResponse<Void> deleteSchedule(@PathVariable long id) {
        adminContentService.deleteSchedule(id);
        return ApiResponse.ok();
    }
}
