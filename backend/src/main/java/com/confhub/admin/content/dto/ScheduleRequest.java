package com.confhub.admin.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ScheduleRequest(
        @NotBlank(message = "日期不能为空")
        String itemDate,

        String startTime,
        String endTime,

        @NotBlank(message = "日程标题不能为空")
        @Size(max = 300, message = "日程标题过长")
        String title,

        String itemType,

        @Size(max = 200, message = "地点过长")
        String location,

        String description,
        Integer displayOrder) {
}
