package com.codebuddy.demo.dto;

public record BabyCareRecordResponse(
        Long id,
        String type,
        String typeName,
        String occurredAt,
        Integer amountMl,
        String note,
        String createdBy,
        String createdAt
) {
}
