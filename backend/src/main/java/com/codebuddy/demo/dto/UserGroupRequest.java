package com.codebuddy.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UserGroupRequest(
        @NotBlank(message = "用户组编码不能为空")
        @Size(max = 50, message = "用户组编码长度不能超过50")
        String code,
        @NotBlank(message = "用户组名称不能为空")
        @Size(max = 100, message = "用户组名称长度不能超过100")
        String name,
        @Size(max = 255, message = "用户组说明长度不能超过255")
        String description,
        List<Long> userIds,
        List<Long> permissionIds
) {
}
