package com.codebuddy.demo.dto;

public record BabyCareDailyReportResponse(
        String date,
        long feedingCount,
        long stoolCount,
        int totalAmountMl,
        String firstRecordAt,
        String lastRecordAt
) {
}
