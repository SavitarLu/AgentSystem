package com.codebuddy.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SystemSettingUpdateRequest(
        @NotBlank(message = "配置值不能为空")
        @Size(max = 1000, message = "配置值长度不能超过1000")
        String value
) {
}
