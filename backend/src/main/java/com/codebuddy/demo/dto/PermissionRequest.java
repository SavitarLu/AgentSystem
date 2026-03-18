package com.codebuddy.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PermissionRequest(
        @NotBlank(message = "权限编码不能为空")
        @Size(max = 50, message = "权限编码长度不能超过50")
        String code,
        @NotBlank(message = "权限名称不能为空")
        @Size(max = 100, message = "权限名称长度不能超过100")
        String name,
        @NotBlank(message = "所属模块不能为空")
        @Size(max = 50, message = "所属模块长度不能超过50")
        String module,
        @Size(max = 255, message = "权限说明长度不能超过255")
        String description
) {
}
