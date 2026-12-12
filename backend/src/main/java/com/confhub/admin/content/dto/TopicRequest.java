package com.confhub.admin.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TopicRequest(
        @NotBlank(message = "专题名称不能为空")
        @Size(max = 200, message = "专题名称过长")
        String name,

        String description,
        Integer reportCount,
        Integer displayOrder) {
}
