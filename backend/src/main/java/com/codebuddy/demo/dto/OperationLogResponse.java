package com.codebuddy.demo.dto;

public record OperationLogResponse(
        Long id,
        String module,
        String action,
        String operator,
        String detail,
        String createdAt
) {
}
