package com.confhub.admin.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DateRequest(
        @NotBlank(message = "日期编码不能为空")
        @Size(max = 50, message = "日期编码过长")
        String code,

        @NotBlank(message = "日期标题不能为空")
        @Size(max = 100, message = "日期标题过长")
        String title,

        String startAt,
        String endAt,
        Integer displayOrder) {
}
