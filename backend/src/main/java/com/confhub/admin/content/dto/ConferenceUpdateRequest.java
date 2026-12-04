package com.confhub.admin.content.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ConferenceUpdateRequest(
        @NotBlank(message = "会议名称不能为空")
        @Size(max = 200, message = "会议名称过长")
        String name,

        String introduction,
        String cfpText,

        @Size(max = 300, message = "会议地点过长")
        String venue,

        @Email(message = "联系邮箱格式不正确")
        @Size(max = 255, message = "联系邮箱过长")
        String contactEmail,

        @Size(max = 30, message = "联系电话过长")
        String contactPhone) {
}
