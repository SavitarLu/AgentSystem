package com.codebuddy.demo.dto;

public record PermissionResponse(
        Long id,
        String code,
        String name,
        String module,
        String description
) {
}
