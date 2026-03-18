package com.codebuddy.demo.dto;

public record SystemSettingResponse(
        Long id,
        String settingKey,
        String name,
        String category,
        String value
) {
}
