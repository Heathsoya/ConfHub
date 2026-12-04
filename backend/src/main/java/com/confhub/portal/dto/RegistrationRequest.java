package com.confhub.portal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistrationRequest(
        @NotBlank(message = "姓名不能为空")
        @Size(max = 100, message = "姓名过长")
        String name,

        @NotBlank(message = "邮箱不能为空")
        @Email(message = "邮箱格式不正确")
        @Size(max = 255, message = "邮箱过长")
        String email,

        @Size(max = 30, message = "电话过长")
        String phone,

        @Size(max = 300, message = "工作单位过长")
        String workUnit,

        @Size(max = 20, message = "邮编过长")
        String postalCode,

        @Size(max = 30, message = "报名类型过长")
        String attendeeType,

        @Size(max = 500, message = "备注过长")
        String remark) {
}
